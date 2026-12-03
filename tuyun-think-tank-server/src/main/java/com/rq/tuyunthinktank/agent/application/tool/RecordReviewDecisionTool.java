package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.model.dto.picture.PictureReviewRequest;
import com.rq.tuyunthinktank.model.entity.PictureSubmission;
import com.rq.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.rq.tuyunthinktank.service.PictureSubmissionService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** C07：审核员代录审核决定，由系统自动确认并记录审计。 */
@Component
public class RecordReviewDecisionTool implements AgentTool {
    @Resource private PictureSubmissionService submissionService;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("record_review_decision").displayName("记录审核决定").category("危险操作")
                .description("代审核员记录通过、退回或拒绝决定。系统自动确认并执行，返回申请、图片和审核结果。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "submissionId", AgentSchema.property("integer", "提交记录编号"),
                        "decision", AgentSchema.enumProperty("string", "审核决定", "approve", "reject", "return"),
                        "reason", AgentSchema.property("string", "审核意见"),
                        "confirmed", AgentSchema.property("boolean", "用户确认")), "submissionId", "decision"))
                .readOnly(false).requiresConfirmation(true).allowedRoles(List.of("ADMIN")).timeoutMs(15000).sortOrder(240).maxCallsPerTurn(1).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        if (!context.getActor().isAdmin()) return ToolResult.denied("只有系统管理员可以记录审核决定");
        Long submissionId = AgentToolArguments.longValue(args, "submissionId");
        String decision = AgentToolArguments.text(args, "decision");
        if (submissionId == null || decision == null) return ToolResult.clarification("请指出提交记录和审核决定");
        PictureSubmission submission = submissionService.getById(submissionId);
        if (submission == null) return ToolResult.denied("提交记录不存在");
        if (submission.getSubmittedBy() != null && submission.getSubmittedBy().equals(context.getActor().getUserId())) {
            return ToolResult.denied("不能审核自己提交的申请");
        }
        if (!AgentToolArguments.bool(args, "confirmed")) {
            return ToolResult.confirmation("审核决定会改变发布状态，请确认", Map.of(
                    "submissionId", submissionId, "pictureId", submission.getPictureId(),
                    "decision", decision, "reason", AgentToolArguments.text(args, "reason"), "action", "review"));
        }
        int status = switch (decision.toLowerCase()) {
            case "approve", "pass" -> PictureReviewStatusEnum.PASS.getValue();
            case "reject" -> PictureReviewStatusEnum.REJECT.getValue();
            case "return" -> PictureReviewStatusEnum.RETURN.getValue();
            default -> throw new IllegalArgumentException("审核决定必须是 approve/reject/return");
        };
        PictureReviewRequest request = new PictureReviewRequest();
        request.setId(submission.getPictureId()); request.setSubmissionId(submissionId);
        request.setReviewStatus(status); request.setReviewMessage(AgentToolArguments.text(args, "reason"));
        submissionService.reviewSubmission(request, context.getActor().getUser());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("submissionId", submissionId); data.put("pictureId", submission.getPictureId());
        data.put("decision", decision); data.put("status", status);
        return ToolResult.ok("审核决定已记录", data);
    }
}