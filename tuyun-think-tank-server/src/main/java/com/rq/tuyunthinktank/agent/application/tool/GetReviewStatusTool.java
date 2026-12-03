package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.PictureSubmission;
import com.rq.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.PictureSubmissionService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/** A08：查询一张图片的最近一次入库申请和审核状态。 */
@Component
public class GetReviewStatusTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Resource private AgentToolSupport support;
    @Resource private PictureSubmissionService submissionService;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("get_review_status").displayName("查询审核进度").category("审核")
                .description("查询本人有权查看图片的最近一次入库申请状态、审核意见和图片当前状态。")
                .inputSchema(AgentSchema.schema(Map.of("pictureId", AgentSchema.property("integer", "图片编号"), "submissionId", AgentSchema.property("integer", "提交记录编号")), "pictureId"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(8000).sortOrder(80).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long pictureId = AgentToolArguments.longValue(args, "pictureId");
        Long submissionId = AgentToolArguments.longValue(args, "submissionId");
        if (pictureId == null && submissionId == null) return ToolResult.clarification("请告诉我需要查询的图片编号或申请编号");
        PictureSubmission submission = submissionId == null ? support.latestSubmission(pictureId) : submissionService.getById(submissionId);
        if (submission != null) pictureId = submission.getPictureId();
        Picture picture = pictureService.getById(pictureId);
        if (picture == null || !permissionService.canView(picture, context.getActor().getUser())) {
            return ToolResult.denied("图片不存在或没有查看权限");
        }
        if (context.getActor().getUser() != null && !context.getActor().isAdmin()
                && !permissionService.canEdit(picture, context.getActor().getUser())) {
            return ToolResult.denied("只有提交人或管理员可以查看审核意见");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pictureId", pictureId);
        data.put("pictureStatus", picture.getReviewStatus());
        data.put("pictureStatusText", reviewText(picture.getReviewStatus()));
        data.put("submissionId", submission == null ? null : submission.getId());
        data.put("submissionStatus", submission == null ? null : submission.getStatus());
        data.put("submissionVersion", submission == null ? null : submission.getVersion());
        data.put("reviewMessage", submission == null ? picture.getReviewMessage() : submission.getReviewMessage());
        data.put("reviewedAt", submission == null ? null : submission.getReviewedAt());
        return ToolResult.ok(submission == null ? "这张图片还没有提交记录" : "已查询到最近一次入库申请", data);
    }

    private String reviewText(Integer status) {
        if (status == null) return "未知";
        try { return PictureReviewStatusEnum.getEnumByValue(status).getText(); }
        catch (Exception e) { return String.valueOf(status); }
    }
}