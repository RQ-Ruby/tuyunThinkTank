package com.rq.tuyunthinktank.review.application.service;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.exception.ThrowUtils;
import com.rq.tuyunthinktank.mapper.PictureSubmissionMapper;
import com.rq.tuyunthinktank.model.entity.PictureSubmission;
import com.rq.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.rq.tuyunthinktank.model.enums.PictureSubmissionStatusEnum;
import com.rq.tuyunthinktank.review.application.event.PictureReviewedEvent;
import com.rq.tuyunthinktank.review.application.event.PictureSubmittedEvent;
import com.rq.tuyunthinktank.review.domain.ReviewDecision;
import com.rq.tuyunthinktank.review.domain.ReviewWorkflowStatus;
import com.rq.tuyunthinktank.review.infrastructure.client.FlowableRestClient;
import com.rq.tuyunthinktank.review.infrastructure.client.FlowableRestException;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableHistoricProcessInstance;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableProcessInstance;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableTask;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableVariable;
import com.rq.tuyunthinktank.review.infrastructure.persistence.entity.PictureReviewWorkflow;
import com.rq.tuyunthinktank.review.infrastructure.persistence.mapper.PictureReviewWorkflowMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 图片审批流程编排器。
 *
 * <p>业务提交和审核仍由原有事务更新 MySQL。事务提交后再同步 Flowable，
 * 避免把远程 HTTP 调用放进数据库事务；同步失败时保留投影错误并允许重试。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PictureReviewWorkflowCoordinator {

    public static final String TASK_MANUAL_REVIEW = "manualReviewTask";
    public static final String TASK_AUTHOR_RESUBMIT = "authorResubmitTask";
    private static final String SYNC_PENDING = "PENDING";
    private static final String SYNC_OK = "OK";
    private static final String SYNC_FAILED = "FAILED";

    private final PictureReviewWorkflowMapper workflowMapper;
    private final PictureSubmissionMapper submissionMapper;
    private final FlowableRestClient flowableRestClient;
    private final TuyunProperties properties;

    @EventListener(ApplicationReadyEvent.class)
    public void deployDefinitionOnStartup() {
        TuyunProperties.Flowable flowable = properties.getFlowable();
        if (!flowable.isEnabled() || !flowable.isAutoDeploy()) {
            return;
        }
        try {
            flowableRestClient.ensureProcessDefinition();
            log.info("Flowable 审批流程已就绪，baseUrl={}", flowable.getBaseUrl());
        } catch (Exception e) {
            log.warn("Flowable 审批流程初始化失败，后端仍会启动；云端 Flowable 或 Nacos 配置恢复后可调用同步接口重试：{}",
                    e.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPictureSubmitted(PictureSubmittedEvent event) {
        try {
            handleSubmitted(event);
        } catch (Exception e) {
            log.error("审批流程启动或补交同步失败，pictureId={}, submissionId={}",
                    event.getPictureId(), event.getSubmissionId(), e);
            recordFailure(event.getPictureId(), e.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPictureReviewed(PictureReviewedEvent event) {
        try {
            handleReviewed(event);
        } catch (Exception e) {
            log.error("审批结果同步 Flowable 失败，pictureId={}, submissionId={}",
                    event.getPictureId(), event.getSubmissionId(), e);
            recordFailure(event.getPictureId(), e.getMessage());
        }
    }

    /**
     * 人工审核中禁止隐式覆盖提交版本；退回后才允许作者补交。
     */
    public void assertSubmissionAllowed(Long pictureId) {
        if (!properties.getFlowable().isEnabled()) {
            return;
        }
        PictureReviewWorkflow workflow = findActiveWorkflow(pictureId);
        if (workflow == null) {
            return;
        }
        ReviewWorkflowStatus status = parseStatus(workflow.getStatus());
        if (status == ReviewWorkflowStatus.WAITING_REVIEW) {
            ThrowUtils.throwIf(true, ErrorCode.OPERATION_ERROR, "当前版本正在人工审核，请等待审核结果后再提交");
        }
        if (status == ReviewWorkflowStatus.STARTING || SYNC_FAILED.equals(workflow.getSyncStatus())) {
            ThrowUtils.throwIf(true, ErrorCode.OPERATION_ERROR, "审批流程正在同步，请稍后重试");
        }
        if (status == ReviewWorkflowStatus.WAITING_RESUBMIT) {
            int count = workflow.getResubmitCount() == null ? 0 : workflow.getResubmitCount();
            int max = workflow.getMaxResubmitCount() == null
                    ? properties.getFlowable().getMaxResubmitCount() : workflow.getMaxResubmitCount();
            ThrowUtils.throwIf(count >= max, ErrorCode.OPERATION_ERROR, "补交次数已用尽，不能再次提交");
        }
    }

    /**
     * 从 Flowable 运行态或历史恢复业务投影。管理员可在同步失败后主动调用。
     */
    /**
     * 审核前校验当前客户端任务确实属于该图片正在运行的人工复核节点。
     */
    public void assertReviewTaskAllowed(Long pictureId, String taskId) {
        if (!properties.getFlowable().isEnabled()) {
            return;
        }
        PictureReviewWorkflow workflow = findActiveWorkflow(pictureId);
        if (workflow == null) {
            return;
        }
        if (workflow.getProcessInstanceId() == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "审批流程尚未同步完成，请刷新后重试");
        }
        FlowableTask task = flowableRestClient.findActiveTask(
                workflow.getProcessInstanceId(), TASK_MANUAL_REVIEW);
        if (task == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "当前审核任务已处理或已变化，请刷新审批详情");
        }
        if (taskId != null && !taskId.isBlank() && !Objects.equals(taskId, task.getId())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "审核任务与当前流程不匹配，请刷新后重试");
        }
    }
    public PictureReviewWorkflow synchronize(Long pictureId) {
        PictureReviewWorkflow workflow = findActiveWorkflow(pictureId);
        if (workflow == null) {
            return findLatestWorkflow(pictureId);
        }
        try {
            PictureSubmission latest = workflow.getCurrentSubmissionId() == null
                    ? null : submissionMapper.selectById(workflow.getCurrentSubmissionId());
            if (workflow.getProcessInstanceId() == null && latest != null) {
                attachProcess(workflow, latest);
            }
            if (workflow.getProcessInstanceId() != null) {
                repairTaskIfProjectionBehind(workflow, latest);
                refreshProjection(workflow);
            }
        } catch (Exception e) {
            recordFailure(pictureId, e.getMessage());
            throw e;
        }
        return workflow;
    }

    public PictureReviewWorkflow findActiveWorkflow(Long pictureId) {
        if (pictureId == null) {
            return null;
        }
        return workflowMapper.selectOne(new LambdaQueryWrapper<PictureReviewWorkflow>()
                .eq(PictureReviewWorkflow::getPictureId, pictureId)
                .eq(PictureReviewWorkflow::getActiveKey, 1)
                .last("LIMIT 1"));
    }

    public PictureReviewWorkflow findLatestWorkflow(Long pictureId) {
        if (pictureId == null) {
            return null;
        }
        return workflowMapper.selectOne(new LambdaQueryWrapper<PictureReviewWorkflow>()
                .eq(PictureReviewWorkflow::getPictureId, pictureId)
                .orderByDesc(PictureReviewWorkflow::getId)
                .last("LIMIT 1"));
    }

    private void handleSubmitted(PictureSubmittedEvent event) {
        PictureReviewWorkflow workflow = findActiveWorkflow(event.getPictureId());
        if (workflow == null) {
            workflow = createProjection(event);
            PictureSubmission submission = submissionMapper.selectById(event.getSubmissionId());
            attachProcess(workflow, submission);
            refreshProjection(workflow);
            return;
        }

        if (workflow.getProcessInstanceId() == null) {
            PictureSubmission submission = submissionMapper.selectById(event.getSubmissionId());
            attachProcess(workflow, submission);
            refreshProjection(workflow);
            return;
        }

        FlowableTask authorTask = flowableRestClient.findActiveTask(
                workflow.getProcessInstanceId(), TASK_AUTHOR_RESUBMIT);
        if (authorTask == null) {
            throw new FlowableRestException("当前流程不在作者补交节点，不能创建新的提交版本");
        }
        List<FlowableVariable> variables = buildSubmissionVariables(event);
        variables.removeIf(variable -> "resubmitCount".equals(variable.getName()));
        flowableRestClient.completeTask(authorTask.getId(), variables);

        int nextResubmitCount = (workflow.getResubmitCount() == null ? 0 : workflow.getResubmitCount()) + 1;
        workflow.setCurrentSubmissionId(event.getSubmissionId());
        workflow.setRoundNo(event.getSubmissionVersion());
        workflow.setResubmitCount(nextResubmitCount);
        workflow.setStatus(ReviewWorkflowStatus.STARTING.name());
        workflow.setSyncStatus(SYNC_PENDING);
        workflow.setLastError(null);
        workflowMapper.updateById(workflow);
        refreshProjection(workflow);
    }

    private void handleReviewed(PictureReviewedEvent event) {
        PictureReviewWorkflow workflow = findActiveWorkflow(event.getPictureId());
        if (workflow == null) {
            throw new FlowableRestException("审批流程尚未创建，无法提交审核结果");
        }
        if (workflow.getProcessInstanceId() == null) {
            PictureSubmission submission = submissionMapper.selectById(event.getSubmissionId());
            attachProcess(workflow, submission);
        }
        String taskId = event.getTaskId();
        if (taskId == null || taskId.isBlank()) {
            FlowableTask task = flowableRestClient.findActiveTask(
                    workflow.getProcessInstanceId(), TASK_MANUAL_REVIEW);
            taskId = task == null ? workflow.getCurrentTaskId() : task.getId();
        }
        flowableRestClient.completeTask(taskId, buildReviewVariables(event));
        workflow.setSyncStatus(SYNC_PENDING);
        workflow.setLastError(null);
        workflowMapper.updateById(workflow);
        refreshProjection(workflow);
    }

    private PictureReviewWorkflow createProjection(PictureSubmittedEvent event) {
        Date now = event.getSubmittedAt() == null ? new Date() : event.getSubmittedAt();
        PictureReviewWorkflow workflow = new PictureReviewWorkflow();
        workflow.setPictureId(event.getPictureId());
        workflow.setProcessDefinitionKey(properties.getFlowable().getProcessDefinitionKey());
        workflow.setCurrentSubmissionId(event.getSubmissionId());
        workflow.setSubmitterId(event.getSubmitterId());
        workflow.setStatus(ReviewWorkflowStatus.STARTING.name());
        workflow.setSyncStatus(SYNC_PENDING);
        workflow.setRoundNo(event.getSubmissionVersion());
        workflow.setResubmitCount(0);
        workflow.setMaxResubmitCount(properties.getFlowable().getMaxResubmitCount());
        workflow.setActiveKey(1);
        workflow.setStartedAt(now);
        workflowMapper.insert(workflow);
        return workflow;
    }

    private void attachProcess(PictureReviewWorkflow workflow, PictureSubmission submission) {
        if (submission == null) {
            throw new FlowableRestException("找不到当前提交记录，无法启动审批流程");
        }
        String businessKey = "picture-" + workflow.getPictureId() + "-workflow-" + workflow.getId();
        FlowableProcessInstance process = flowableRestClient.findActiveProcessByBusinessKey(businessKey);
        if (process == null) {
            process = flowableRestClient.startProcess(
                    businessKey,
                    "图片审批-" + workflow.getPictureId(),
                    buildSubmissionVariables(submission));
        }
        workflow.setProcessInstanceId(process.getId());
        workflow.setProcessDefinitionKey(properties.getFlowable().getProcessDefinitionKey());
        workflow.setCurrentSubmissionId(submission.getId());
        workflow.setSubmitterId(submission.getSubmittedBy());
        workflow.setRoundNo(submission.getVersion());
        workflow.setResubmitCount(0);
        workflow.setStatus(ReviewWorkflowStatus.STARTING.name());
        workflow.setSyncStatus(SYNC_PENDING);
        workflow.setLastError(null);
        workflowMapper.updateById(workflow);
    }

    private void repairTaskIfProjectionBehind(PictureReviewWorkflow workflow, PictureSubmission submission) {
        if (submission == null) {
            return;
        }
        List<FlowableTask> tasks = flowableRestClient.listActiveTasks(workflow.getProcessInstanceId());
        FlowableTask manualTask = tasks.stream()
                .filter(task -> TASK_MANUAL_REVIEW.equals(task.getTaskDefinitionKey()))
                .findFirst().orElse(null);
        if (manualTask != null && isFinishedReviewStatus(submission.getStatus())) {
            ReviewDecision decision = toSubmissionDecision(submission.getStatus());
            List<FlowableVariable> variables = new ArrayList<>();
            variables.add(new FlowableVariable("reviewDecision", "string", decision.name()));
            variables.add(new FlowableVariable("reviewMessage", "string",
                    submission.getReviewMessage() == null ? "" : submission.getReviewMessage()));
            if (submission.getReviewerId() != null) {
                variables.add(new FlowableVariable("reviewerId", "string", String.valueOf(submission.getReviewerId())));
            }
            flowableRestClient.completeTask(manualTask.getId(), variables);
            return;
        }

        if (workflow.getCurrentTaskKey() != null
                && TASK_AUTHOR_RESUBMIT.equals(workflow.getCurrentTaskKey())
                && Integer.valueOf(PictureSubmissionStatusEnum.PENDING.getValue()).equals(submission.getStatus())) {
            FlowableTask authorTask = tasks.stream()
                    .filter(task -> TASK_AUTHOR_RESUBMIT.equals(task.getTaskDefinitionKey()))
                    .findFirst().orElse(null);
            if (authorTask != null) {
                List<FlowableVariable> variables = buildSubmissionVariables(submission);
                variables.removeIf(variable -> "resubmitCount".equals(variable.getName()));
                flowableRestClient.completeTask(authorTask.getId(), variables);
                workflow.setCurrentSubmissionId(submission.getId());
                workflow.setRoundNo(submission.getVersion());
                workflow.setResubmitCount((workflow.getResubmitCount() == null ? 0 : workflow.getResubmitCount()) + 1);
                workflowMapper.updateById(workflow);
            }
        }
    }

    private void refreshProjection(PictureReviewWorkflow workflow) {
        if (workflow.getProcessInstanceId() == null) {
            workflow.setStatus(ReviewWorkflowStatus.STARTING.name());
            workflow.setSyncStatus(SYNC_PENDING);
            workflowMapper.updateById(workflow);
            return;
        }
        List<FlowableTask> tasks = flowableRestClient.listActiveTasks(workflow.getProcessInstanceId());
        if (!tasks.isEmpty()) {
            FlowableTask current = chooseCurrentTask(tasks);
            int currentResubmitCount = workflow.getResubmitCount() == null ? 0 : workflow.getResubmitCount();
            int maxResubmitCount = workflow.getMaxResubmitCount() == null
                    ? properties.getFlowable().getMaxResubmitCount() : workflow.getMaxResubmitCount();
            if (TASK_AUTHOR_RESUBMIT.equals(current.getTaskDefinitionKey())
                    && currentResubmitCount >= maxResubmitCount) {
                // 到达上限后结束作者补交节点；流程脚本会把次数加一并在网关进入 RETURN_LIMIT。
                flowableRestClient.completeTask(current.getId(), new ArrayList<>());
                refreshProjection(workflow);
                return;
            }
            workflow.setCurrentTaskId(current.getId());
            workflow.setCurrentTaskKey(current.getTaskDefinitionKey());
            workflow.setCurrentTaskName(current.getName());
            workflow.setCurrentTaskStartedAt(current.getCreateTime());
            workflow.setStatus(TASK_AUTHOR_RESUBMIT.equals(current.getTaskDefinitionKey())
                    ? ReviewWorkflowStatus.WAITING_RESUBMIT.name()
                    : ReviewWorkflowStatus.WAITING_REVIEW.name());
            workflow.setActiveKey(1);
            workflow.setEndedAt(null);
            workflow.setSyncStatus(SYNC_OK);
            workflow.setLastError(null);
            workflowMapper.updateById(workflow);
            return;
        }

        FlowableHistoricProcessInstance history = flowableRestClient.getHistoricProcessInstance(workflow.getProcessInstanceId());
        String endActivityId = flowableRestClient.findEndActivityId(workflow.getProcessInstanceId());
        ReviewWorkflowStatus finalStatus = mapFinalStatus(endActivityId);
        Date endedAt = history == null || history.getEndTime() == null ? new Date() : history.getEndTime();
        workflow.setStatus(finalStatus.name());
        workflow.setActiveKey(null);
        workflow.setCurrentTaskId(null);
        workflow.setCurrentTaskKey(null);
        workflow.setCurrentTaskName(null);
        workflow.setCurrentTaskStartedAt(null);
        workflow.setEndedAt(endedAt);
        workflow.setSyncStatus(SYNC_OK);
        workflow.setLastError(null);
        // MyBatis-Plus updateById 默认忽略 null，结束态必须显式把 activeKey 和任务字段清空。
        workflowMapper.update(null, new LambdaUpdateWrapper<PictureReviewWorkflow>()
                .eq(PictureReviewWorkflow::getId, workflow.getId())
                .set(PictureReviewWorkflow::getStatus, finalStatus.name())
                .set(PictureReviewWorkflow::getActiveKey, null)
                .set(PictureReviewWorkflow::getCurrentTaskId, null)
                .set(PictureReviewWorkflow::getCurrentTaskKey, null)
                .set(PictureReviewWorkflow::getCurrentTaskName, null)
                .set(PictureReviewWorkflow::getCurrentTaskStartedAt, null)
                .set(PictureReviewWorkflow::getEndedAt, endedAt)
                .set(PictureReviewWorkflow::getSyncStatus, SYNC_OK)
                .set(PictureReviewWorkflow::getLastError, null));
    }

    private FlowableTask chooseCurrentTask(List<FlowableTask> tasks) {
        return tasks.stream()
                .filter(task -> TASK_MANUAL_REVIEW.equals(task.getTaskDefinitionKey()))
                .findFirst()
                .orElseGet(() -> tasks.stream()
                        .filter(task -> TASK_AUTHOR_RESUBMIT.equals(task.getTaskDefinitionKey()))
                        .findFirst()
                        .orElse(tasks.get(0)));
    }

    private List<FlowableVariable> buildSubmissionVariables(PictureSubmittedEvent event) {
        List<FlowableVariable> variables = new ArrayList<>();
        variables.add(new FlowableVariable("pictureId", "string", String.valueOf(event.getPictureId())));
        variables.add(new FlowableVariable("submissionId", "string", String.valueOf(event.getSubmissionId())));
        variables.add(new FlowableVariable("submissionVersion", "integer",
                event.getSubmissionVersion() == null ? 1 : event.getSubmissionVersion()));
        variables.add(new FlowableVariable("submitterId", "string", String.valueOf(event.getSubmitterId())));
        variables.add(new FlowableVariable("riskLevel", "string",
                event.getRiskLevel() == null ? "UNKNOWN" : event.getRiskLevel()));
        variables.add(new FlowableVariable("autoReviewed", "boolean", event.isAutoReviewed()));
        variables.add(new FlowableVariable("resubmitCount", "integer", 0));
        variables.add(new FlowableVariable("maxRevisionRounds", "integer",
                properties.getFlowable().getMaxResubmitCount()));
        return variables;
    }

    private List<FlowableVariable> buildSubmissionVariables(PictureSubmission submission) {
        PictureSubmittedEvent event = new PictureSubmittedEvent(
                submission.getPictureId(),
                submission.getId(),
                submission.getVersion(),
                submission.getSubmittedBy(),
                submission.getRiskLevel(),
                Integer.valueOf(1).equals(submission.getAutoReviewed()),
                submission.getSubmittedAt());
        List<FlowableVariable> variables = buildSubmissionVariables(event);
        variables.removeIf(variable -> "resubmitCount".equals(variable.getName()));
        variables.add(new FlowableVariable("resubmitCount", "integer", 0));
        return variables;
    }

    private List<FlowableVariable> buildReviewVariables(PictureReviewedEvent event) {
        List<FlowableVariable> variables = new ArrayList<>();
        variables.add(new FlowableVariable("reviewDecision", "string", toDecision(event.getReviewStatus()).name()));
        variables.add(new FlowableVariable("reviewMessage", "string",
                event.getReviewMessage() == null ? "" : event.getReviewMessage()));
        if (event.getReviewerId() != null) {
            variables.add(new FlowableVariable("reviewerId", "string", String.valueOf(event.getReviewerId())));
        }
        return variables;
    }

    private ReviewDecision toDecision(Integer reviewStatus) {
        if (Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(reviewStatus)) {
            return ReviewDecision.PASS;
        }
        if (Integer.valueOf(PictureReviewStatusEnum.RETURN.getValue()).equals(reviewStatus)) {
            return ReviewDecision.RETURN;
        }
        return ReviewDecision.REJECT;
    }

    private ReviewDecision toSubmissionDecision(Integer submissionStatus) {
        if (Integer.valueOf(PictureSubmissionStatusEnum.PASS.getValue()).equals(submissionStatus)) {
            return ReviewDecision.PASS;
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.RETURN.getValue()).equals(submissionStatus)) {
            return ReviewDecision.RETURN;
        }
        return ReviewDecision.REJECT;
    }


    private boolean isFinishedReviewStatus(Integer submissionStatus) {
        if (submissionStatus == null) {
            return false;
        }
        return submissionStatus == PictureSubmissionStatusEnum.PASS.getValue()
                || submissionStatus == PictureSubmissionStatusEnum.RETURN.getValue()
                || submissionStatus == PictureSubmissionStatusEnum.REJECT.getValue();
    }

    private ReviewWorkflowStatus mapFinalStatus(String endActivityId) {
        if ("autoApprovedEnd".equals(endActivityId)) {
            return ReviewWorkflowStatus.AUTO_APPROVED;
        }
        if ("rejectedEnd".equals(endActivityId)) {
            return ReviewWorkflowStatus.REJECTED;
        }
        if ("resubmitLimitEnd".equals(endActivityId)) {
            return ReviewWorkflowStatus.RETURN_LIMIT;
        }
        return ReviewWorkflowStatus.APPROVED;
    }

    private void recordFailure(Long pictureId, String message) {
        PictureReviewWorkflow workflow = findActiveWorkflow(pictureId);
        if (workflow == null) {
            return;
        }
        workflow.setSyncStatus(SYNC_FAILED);
        workflow.setLastError(truncate(message, 900));
        workflowMapper.updateById(workflow);
    }

    private ReviewWorkflowStatus parseStatus(String status) {
        if (status == null) {
            return ReviewWorkflowStatus.STARTING;
        }
        try {
            return ReviewWorkflowStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            return ReviewWorkflowStatus.STARTING;
        }
    }

    private String truncate(String message, int max) {
        if (message == null) {
            return "审批流程同步失败";
        }
        return message.length() <= max ? message : message.substring(0, max);
    }
}
