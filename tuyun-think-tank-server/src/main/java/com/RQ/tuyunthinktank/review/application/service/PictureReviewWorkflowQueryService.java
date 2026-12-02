package com.RQ.tuyunthinktank.review.application.service;

import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.mapper.PictureMapper;
import com.RQ.tuyunthinktank.mapper.PictureSubmissionMapper;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.PictureSubmission;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureSubmissionStatusEnum;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewEngineEventVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewSummaryVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewTimelineEventVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewTodoPageVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewTodoVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewWorkflowVO;
import com.RQ.tuyunthinktank.review.domain.ReviewWorkflowStatus;
import com.RQ.tuyunthinktank.review.infrastructure.client.FlowableRestClient;
import com.RQ.tuyunthinktank.review.infrastructure.client.model.FlowableHistoricTask;
import com.RQ.tuyunthinktank.review.infrastructure.persistence.entity.PictureReviewWorkflow;
import com.RQ.tuyunthinktank.review.infrastructure.persistence.mapper.PictureReviewWorkflowMapper;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 审批流程查询与读模型组装。
 */
@Service
@RequiredArgsConstructor
public class PictureReviewWorkflowQueryService {

    private final PictureReviewWorkflowMapper workflowMapper;
    private final PictureSubmissionMapper submissionMapper;
    private final PictureMapper pictureMapper;
    private final UserService userService;
    private final FlowableRestClient flowableRestClient;
    private final PictureReviewWorkflowCoordinator workflowCoordinator;
    private final TuyunProperties properties;

    public PictureReviewWorkflowVO getDetail(Long pictureId, boolean admin) {
        PictureReviewWorkflow workflow = workflowCoordinator.findActiveWorkflow(pictureId);
        if (workflow == null) {
            workflow = workflowCoordinator.findLatestWorkflow(pictureId);
        }
        return buildDetail(pictureId, admin, workflow);
    }

    public PictureReviewWorkflowVO getDetailByWorkflowId(Long workflowId, boolean admin) {
        PictureReviewWorkflow workflow = workflowMapper.selectById(workflowId);
        if (workflow == null) {
            return null;
        }
        return buildDetail(workflow.getPictureId(), admin, workflow);
    }

    private PictureReviewWorkflowVO buildDetail(Long pictureId, boolean admin, PictureReviewWorkflow workflow) {
        Picture picture = pictureMapper.selectById(pictureId);
        List<PictureSubmission> submissions = listSubmissions(pictureId);
        PictureReviewWorkflowVO vo = new PictureReviewWorkflowVO();
        vo.setPictureId(pictureId);
        if (picture != null) {
            vo.setPictureName(picture.getName());
            vo.setPictureUrl(picture.getUrl());
            vo.setThumbnailUrl(picture.getThumbnailUrl());
        }
        vo.setEngineAvailable(properties.getFlowable().isEnabled());
        Map<Long, User> timelineUsers = loadTimelineUsers(submissions);
        if (workflow == null) {
            vo.setStatus("NOT_STARTED");
            vo.setStatusText("尚未进入审批流程");
            vo.setSyncStatus("NONE");
            buildTimeline(vo, submissions, null, timelineUsers);
            return vo;
        }

        vo.setWorkflowId(workflow.getId());
        vo.setProcessInstanceId(workflow.getProcessInstanceId());
        vo.setStatus(workflow.getStatus());
        vo.setStatusText(statusText(workflow.getStatus()));
        vo.setSyncStatus(workflow.getSyncStatus());
        vo.setSyncError(workflow.getLastError());
        vo.setCurrentTaskId(workflow.getCurrentTaskId());
        vo.setCurrentNodeKey(workflow.getCurrentTaskKey());
        vo.setCurrentNodeName(workflow.getCurrentTaskName());
        vo.setCurrentSubmissionId(workflow.getCurrentSubmissionId());
        vo.setRoundNo(workflow.getRoundNo());
        vo.setResubmitCount(workflow.getResubmitCount());
        vo.setMaxResubmitCount(workflow.getMaxResubmitCount());
        vo.setStartedAt(workflow.getStartedAt());
        vo.setEndedAt(workflow.getEndedAt());
        vo.setAvailableActions(availableActions(workflow, admin));
        buildTimeline(vo, submissions, workflow, timelineUsers);
        buildEngineEvents(vo, workflow);
        return vo;
    }

    public PictureReviewTodoPageVO listTodo(long current, long pageSize) {
        Page<PictureReviewWorkflow> page = new Page<>(current, pageSize);
        Page<PictureReviewWorkflow> result = workflowMapper.selectPage(page,
                new LambdaQueryWrapper<PictureReviewWorkflow>()
                        .eq(PictureReviewWorkflow::getActiveKey, 1)
                        .eq(PictureReviewWorkflow::getStatus, ReviewWorkflowStatus.WAITING_REVIEW.name())
                        .orderByAsc(PictureReviewWorkflow::getCurrentTaskStartedAt)
                        .orderByDesc(PictureReviewWorkflow::getId));

        PictureReviewTodoPageVO voPage = new PictureReviewTodoPageVO();
        voPage.setCurrent(result.getCurrent());
        voPage.setPageSize(result.getSize());
        voPage.setTotal(result.getTotal());
        voPage.setSummary(summary());
        List<PictureReviewWorkflow> workflows = result.getRecords();
        if (workflows.isEmpty()) {
            return voPage;
        }

        Set<Long> pictureIds = workflows.stream().map(PictureReviewWorkflow::getPictureId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> submissionIds = workflows.stream().map(PictureReviewWorkflow::getCurrentSubmissionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Picture> pictureMap = pictureIds.isEmpty() ? Collections.emptyMap()
                : pictureMapper.selectBatchIds(pictureIds).stream()
                .collect(Collectors.toMap(Picture::getId, Function.identity()));
        Map<Long, PictureSubmission> submissionMap = submissionIds.isEmpty() ? Collections.emptyMap()
                : submissionMapper.selectBatchIds(submissionIds).stream()
                .collect(Collectors.toMap(PictureSubmission::getId, Function.identity()));
        Set<Long> userIds = submissionMap.values().stream().map(PictureSubmission::getSubmittedBy)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<PictureReviewTodoVO> records = new ArrayList<>();
        for (PictureReviewWorkflow workflow : workflows) {
            PictureReviewTodoVO item = new PictureReviewTodoVO();
            item.setWorkflowId(workflow.getId());
            item.setPictureId(workflow.getPictureId());
            item.setSubmissionId(workflow.getCurrentSubmissionId());
            item.setCurrentNodeKey(workflow.getCurrentTaskKey());
            item.setCurrentNodeName(workflow.getCurrentTaskName());
            item.setCurrentTaskId(workflow.getCurrentTaskId());
            item.setResubmitCount(workflow.getResubmitCount());
            item.setMaxResubmitCount(workflow.getMaxResubmitCount());
            item.setSyncStatus(workflow.getSyncStatus());
            Picture picture = pictureMap.get(workflow.getPictureId());
            if (picture != null) {
                item.setPictureName(picture.getName());
                item.setThumbnailUrl(picture.getThumbnailUrl());
            }
            PictureSubmission submission = submissionMap.get(workflow.getCurrentSubmissionId());
            if (submission != null) {
                item.setSubmissionVersion(submission.getVersion());
                item.setSubmittedAt(submission.getSubmittedAt());
                item.setRiskLevel(submission.getRiskLevel());
                item.setDetectionReason(submission.getDetectionReason());
                User submitter = userMap.get(submission.getSubmittedBy());
                item.setSubmitterName(submitter == null ? null : submitter.getUserName());
            }
            Date taskStartedAt = workflow.getCurrentTaskStartedAt() == null
                    ? workflow.getStartedAt() : workflow.getCurrentTaskStartedAt();
            item.setWaitingMinutes(minutesBetween(taskStartedAt, new Date()));
            records.add(item);
        }
        voPage.setRecords(records);
        return voPage;
    }

    public PictureReviewSummaryVO summary() {
        PictureReviewSummaryVO summary = new PictureReviewSummaryVO();
        summary.setPendingReview(workflowMapper.selectCount(new LambdaQueryWrapper<PictureReviewWorkflow>()
                .eq(PictureReviewWorkflow::getActiveKey, 1)
                .eq(PictureReviewWorkflow::getStatus, ReviewWorkflowStatus.WAITING_REVIEW.name())));
        summary.setWaitingResubmit(workflowMapper.selectCount(new LambdaQueryWrapper<PictureReviewWorkflow>()
                .eq(PictureReviewWorkflow::getActiveKey, 1)
                .eq(PictureReviewWorkflow::getStatus, ReviewWorkflowStatus.WAITING_RESUBMIT.name())));
        summary.setSyncFailed(workflowMapper.selectCount(new LambdaQueryWrapper<PictureReviewWorkflow>()
                .eq(PictureReviewWorkflow::getActiveKey, 1)
                .eq(PictureReviewWorkflow::getSyncStatus, "FAILED")));
        Date todayStart = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        summary.setCompletedToday(workflowMapper.selectCount(new LambdaQueryWrapper<PictureReviewWorkflow>()
                .isNull(PictureReviewWorkflow::getActiveKey)
                .ge(PictureReviewWorkflow::getEndedAt, todayStart)
                .in(PictureReviewWorkflow::getStatus,
                        ReviewWorkflowStatus.AUTO_APPROVED.name(),
                        ReviewWorkflowStatus.APPROVED.name(),
                        ReviewWorkflowStatus.REJECTED.name(),
                        ReviewWorkflowStatus.RETURN_LIMIT.name())));
        return summary;
    }

    private List<PictureSubmission> listSubmissions(Long pictureId) {
        return submissionMapper.selectList(new LambdaQueryWrapper<PictureSubmission>()
                .eq(PictureSubmission::getPictureId, pictureId)
                .orderByAsc(PictureSubmission::getVersion));
    }

    private void buildTimeline(PictureReviewWorkflowVO vo, List<PictureSubmission> submissions,
                               PictureReviewWorkflow workflow, Map<Long, User> userMap) {
        List<PictureReviewTimelineEventVO> events = new ArrayList<>();
        for (PictureSubmission submission : submissions) {
            PictureReviewTimelineEventVO submitted = event(
                    "submission-" + submission.getId(),
                    "SUBMISSION",
                    "第 " + submission.getVersion() + " 次提交",
                    submission.getSnapshotIntroduction(),
                    "DONE",
                    submission.getVersion(),
                    null,
                    submission.getSubmittedAt());
            submitted.setActorName(userName(userMap, submission.getSubmittedBy()));
            events.add(submitted);

            if (Integer.valueOf(1).equals(submission.getAutoReviewed())) {
                PictureReviewTimelineEventVO ai = event(
                        "ai-" + submission.getId(),
                        "AI_REVIEW",
                        "AI 初审通过",
                        submission.getDetectionReason(),
                        "DONE",
                        submission.getVersion(),
                        "PASS",
                        submission.getReviewedAt() == null ? submission.getDetectionAt() : submission.getReviewedAt());
                ai.setActorName("AI 安全检测");
                events.add(ai);
            } else if (Integer.valueOf(PictureSubmissionStatusEnum.PENDING.getValue()).equals(submission.getStatus())) {
                boolean active = workflow != null
                        && Objects.equals(workflow.getCurrentSubmissionId(), submission.getId())
                        && ReviewWorkflowStatus.WAITING_REVIEW.name().equals(workflow.getStatus());
                PictureReviewTimelineEventVO review = event(
                        "review-" + submission.getId(),
                        "MANUAL_REVIEW",
                        "等待人工复核",
                        submission.getDetectionReason(),
                        active ? "ACTIVE" : "WAITING",
                        submission.getVersion(),
                        null,
                        submission.getSubmittedAt());
                review.setActorName("审核组");
                events.add(review);
            } else if (submission.getReviewedAt() != null) {
                String decision = decisionText(submission.getStatus());
                PictureReviewTimelineEventVO reviewed = event(
                        "decision-" + submission.getId(),
                        "DECISION",
                        decision,
                        submission.getReviewMessage(),
                        statusForSubmission(submission.getStatus()),
                        submission.getVersion(),
                        decisionCode(submission.getStatus()),
                        submission.getReviewedAt());
                reviewed.setActorName(userName(userMap, submission.getReviewerId()));
                events.add(reviewed);
            }
        }

        if (workflow != null && ReviewWorkflowStatus.WAITING_RESUBMIT.name().equals(workflow.getStatus())) {
            PictureReviewTimelineEventVO resubmit = event(
                    "resubmit-" + workflow.getId(),
                    "RESUBMIT",
                    "等待作者修改并重提",
                    "审核已退回，修改后再次提交会回到人工复核节点",
                    "ACTIVE",
                    workflow.getRoundNo(),
                    "RETURN",
                    workflow.getCurrentTaskStartedAt());
            events.add(resubmit);
        }
        if (workflow != null && workflow.getEndedAt() != null) {
            events.add(event(
                    "end-" + workflow.getId(),
                    "END",
                    statusText(workflow.getStatus()),
                    "审批流程已结束",
                    "DONE",
                    workflow.getRoundNo(),
                    null,
                    workflow.getEndedAt()));
        }
        events.sort(Comparator.comparing(PictureReviewTimelineEventVO::getOccurredAt,
                Comparator.nullsLast(Comparator.naturalOrder())));
        vo.setEvents(events);
    }

    private void buildEngineEvents(PictureReviewWorkflowVO vo, PictureReviewWorkflow workflow) {
        if (!properties.getFlowable().isEnabled() || !StringUtils.hasText(workflow.getProcessInstanceId())) {
            vo.setEngineAvailable(false);
            return;
        }
        try {
            List<FlowableHistoricTask> tasks = flowableRestClient.listHistoricTasks(workflow.getProcessInstanceId());
            List<PictureReviewEngineEventVO> events = new ArrayList<>();
            for (FlowableHistoricTask task : tasks) {
                PictureReviewEngineEventVO event = new PictureReviewEngineEventVO();
                event.setId(task.getId());
                event.setNodeKey(task.getTaskDefinitionKey());
                event.setNodeName(task.getName());
                event.setNodeType("userTask");
                event.setAssignee(task.getAssignee());
                event.setStartedAt(task.getStartTime());
                event.setEndedAt(task.getEndTime());
                event.setStatus(task.getEndTime() == null ? "ACTIVE" : "DONE");
                events.add(event);
            }
            vo.setEngineEvents(events);
            vo.setEngineAvailable(true);
        } catch (Exception e) {
            vo.setEngineAvailable(false);
            if (!StringUtils.hasText(vo.getSyncError())) {
                vo.setSyncError(e.getMessage());
            }
        }
    }

    private List<String> availableActions(PictureReviewWorkflow workflow, boolean admin) {
        if (workflow == null) {
            return Collections.emptyList();
        }
        if (admin && ReviewWorkflowStatus.WAITING_REVIEW.name().equals(workflow.getStatus())) {
            return List.of("PASS", "RETURN", "REJECT");
        }
        if (!admin && ReviewWorkflowStatus.WAITING_RESUBMIT.name().equals(workflow.getStatus())) {
            int count = workflow.getResubmitCount() == null ? 0 : workflow.getResubmitCount();
            int max = workflow.getMaxResubmitCount() == null ? 0 : workflow.getMaxResubmitCount();
            if (count < max) {
                return List.of("RESUBMIT");
            }
        }
        return Collections.emptyList();
    }

    private PictureReviewTimelineEventVO event(String id, String kind, String title, String description,
                                               String status, Integer version, String decision, Date time) {
        PictureReviewTimelineEventVO event = new PictureReviewTimelineEventVO();
        event.setEventId(id);
        event.setKind(kind);
        event.setTitle(title);
        event.setDescription(description);
        event.setStatus(status);
        event.setSubmissionVersion(version);
        event.setDecision(decision);
        event.setOccurredAt(time);
        return event;
    }

    private String statusText(String status) {
        if (!StringUtils.hasText(status)) {
            return ReviewWorkflowStatus.STARTING.getText();
        }
        try {
            return ReviewWorkflowStatus.valueOf(status).getText();
        } catch (IllegalArgumentException e) {
            return status;
        }
    }

    private String decisionText(Integer submissionStatus) {
        if (Integer.valueOf(PictureSubmissionStatusEnum.PASS.getValue()).equals(submissionStatus)) {
            return "人工复核通过";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.RETURN.getValue()).equals(submissionStatus)) {
            return "人工退回修改";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.SUPERSEDED.getValue()).equals(submissionStatus)) {
            return "已被新提交替代";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.REJECT.getValue()).equals(submissionStatus)) {
            return "人工审核拒绝";
        }
        return "审核结果已更新";
    }

    private String decisionCode(Integer submissionStatus) {
        if (Integer.valueOf(PictureSubmissionStatusEnum.PASS.getValue()).equals(submissionStatus)) {
            return "PASS";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.RETURN.getValue()).equals(submissionStatus)) {
            return "RETURN";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.SUPERSEDED.getValue()).equals(submissionStatus)) {
            return "SUPERSEDED";
        }
        return "REJECT";
    }

    private String statusForSubmission(Integer submissionStatus) {
        if (Integer.valueOf(PictureSubmissionStatusEnum.PASS.getValue()).equals(submissionStatus)) {
            return "DONE";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.RETURN.getValue()).equals(submissionStatus)) {
            return "RETURNED";
        }
        if (Integer.valueOf(PictureSubmissionStatusEnum.SUPERSEDED.getValue()).equals(submissionStatus)) {
            return "SUPERSEDED";
        }
        return "REJECTED";
    }

    private long minutesBetween(Date start, Date end) {
        if (start == null) {
            return 0;
        }
        return Math.max(0, (end.getTime() - start.getTime()) / 60000);
    }

    private Map<Long, User> loadTimelineUsers(List<PictureSubmission> submissions) {
        Set<Long> userIds = submissions.stream()
                .flatMap(item -> java.util.stream.Stream.of(item.getSubmittedBy(), item.getReviewerId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private String userName(Map<Long, User> userMap, Long userId) {
        if (userId == null) {
            return null;
        }
        User user = userMap.get(userId);
        return user == null ? null : user.getUserName();
    }
}
