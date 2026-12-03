package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.application.service.AgentImageEditService;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentEditTask;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/** C01：旋转、裁剪或扩图，先生成预览。 */
@Component
public class EditImagePreviewTool implements AgentTool {
    @Resource private AgentImageEditService editService;
    @Resource private AgentToolSupport support;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("edit_image_preview").displayName("生成并保存预览").category("编辑")
                .description("旋转或裁剪并生成预览，成功后自动另存草稿；扩图会创建异步任务。原图不会被覆盖。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "图片编号"),
                        "operation", AgentSchema.enumProperty("string", "操作", "rotate", "crop", "expand"),
                        "degrees", AgentSchema.property("integer", "旋转角度"),
                        "x", AgentSchema.property("integer", "裁剪起点 x"),
                        "y", AgentSchema.property("integer", "裁剪起点 y"),
                        "width", AgentSchema.property("integer", "裁剪宽度"),
                        "height", AgentSchema.property("integer", "裁剪高度"),
                        "prompt", AgentSchema.property("string", "扩图提示词")), "pictureId", "operation"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(60000).sortOrder(180).maxCallsPerTurn(3).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        Long pictureId = AgentToolArguments.longValue(args, "pictureId");
        String operation = AgentToolArguments.text(args, "operation");
        if (pictureId == null || operation == null) return ToolResult.clarification("请说明要编辑哪张图片以及操作");
        support.editablePicture(pictureId, context.getActor().getUser());
        try {
            AgentEditTask task = editService.create(context.getActor().getUser(), pictureId, operation, args);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("kind", "image_preview");
            data.put("taskId", task.getId());
            data.put("operation", task.getOperation());
            data.put("status", task.getStatus());
            data.put("previewUrl", task.getPreviewUrl());
            data.put("externalTaskId", task.getExternalTaskId());
            int outputWidth = number(args, "width");
            int outputHeight = number(args, "height");
            if (outputWidth > 0 && outputHeight > 0) {
                data.put("outputWidth", outputWidth);
                data.put("outputHeight", outputHeight);
                data.put("ratio", ratio(outputWidth, outputHeight));
            }
            String message = "预览任务已创建";
            if ("SUCCEEDED".equals(task.getStatus()) && task.getPreviewUrl() != null) {
                try {
                    var draft = editService.saveDraft(context.getActor().getUser(), task.getId(), null);
                    data.put("draftPictureId", draft.getId());
                    data.put("draftDetailUrl", "/picture/" + draft.getId());
                    data.put("draftSpaceId", draft.getSpaceId());
                    data.put("savedToDraft", true);
                    message = "预览已生成，并自动保存为草稿";
                } catch (Exception saveError) {
                    data.put("savedToDraft", false);
                    data.put("autoSaveError", saveError.getMessage());
                    message = "预览已生成，但自动保存草稿失败";
                }
            }
            return ToolResult.ok(message, data);
        } catch (Exception e) {
            return ToolResult.failed("图片预览生成失败：" + e.getMessage(), "EDIT_FAILED", true);
        }
    }

    private int number(Map<String, Object> args, String key) {
        Object value = args.get(key);
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private String ratio(int width, int height) {
        int divisor = gcd(width, height);
        return (width / divisor) + ":" + (height / divisor);
    }

    private int gcd(int left, int right) {
        return right == 0 ? left : gcd(right, left % right);
    }
}
