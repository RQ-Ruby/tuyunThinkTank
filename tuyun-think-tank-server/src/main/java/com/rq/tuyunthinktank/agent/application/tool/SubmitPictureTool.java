package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/** A07：将草稿提交或重新提交审核。 */
@Component
public class SubmitPictureTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private AgentToolSupport support;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("submit_picture").displayName("提交入库").category("写入")
                .description("把本人有编辑权限的草稿提交到正常入库审核流程，返回真实申请编号。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "草稿图片编号"),
                        "requestId", AgentSchema.property("string", "提交幂等编号，可不填")
                ), "pictureId")).readOnly(false).requiresConfirmation(true).timeoutMs(15000).sortOrder(70).maxCallsPerTurn(3).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long pictureId = AgentToolArguments.longValue(args, "pictureId");
        if (pictureId == null) return ToolResult.clarification("请说明要提交哪张图片");
        User user = context.getActor().getUser();
        Picture picture = support.editablePicture(pictureId, user);
        if (!Integer.valueOf(1).equals(picture.getIsDraft())) {
            return ToolResult.failed("这张图片不是草稿，不能重复提交", "NOT_DRAFT", false);
        }
        String requestId = AgentToolArguments.text(args, "requestId");
        if (requestId == null || requestId.isBlank()) requestId = context.getTurn().getClientRequestId();
        Long submissionId = pictureService.submitPicture(picture.getId(), requestId, user);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pictureId", picture.getId());
        data.put("submissionId", submissionId);
        data.put("status", "SUBMITTED");
        return ToolResult.ok("已提交到审核流程，申请编号为 " + submissionId, data);
    }
}
