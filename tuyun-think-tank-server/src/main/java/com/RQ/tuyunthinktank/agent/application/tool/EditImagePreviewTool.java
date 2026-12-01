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
        return ToolDescriptor.builder().name("edit_image_preview").displayName("生成图片预览").category("编辑")
                .description("旋转、裁剪或扩图并生成预览。预览不会覆盖原图；扩图会创建异步任务。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "图片编号"),
                        "operation", AgentSchema.enumProperty("string", "操作", "rotate", "crop", "expand"),
                        "degrees", AgentSchema.property("integer", "旋转角度"),
                        "x", AgentSchema.property("integer", "裁剪起点 x"),
                        "y", AgentSchema.property("integer", "裁剪起点 y"),
                        "width", AgentSchema.property("integer", "裁剪宽度"),
                        "height", AgentSchema.property("integer", "裁剪高度"),
                        "prompt", AgentSchema.property("string", "扩图提示词")), "pictureId", "operation"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(60000).sortOrder(180).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        Long pictureId = AgentToolArguments.longValue(args, "pictureId");
        String operation = AgentToolArguments.text(args, "operation");
        if (pictureId == null || operation == null) return ToolResult.clarification("请说明要编辑哪张图片以及操作");
        support.editablePicture(pictureId, context.getActor().getUser());
        try {
            AgentEditTask task = editService.create(context.getActor().getUser(), pictureId, operation, args);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("taskId", task.getId()); data.put("operation", task.getOperation());
            data.put("status", task.getStatus()); data.put("previewUrl", task.getPreviewUrl());
            data.put("externalTaskId", task.getExternalTaskId());
            return ToolResult.ok("预览任务已创建", data);
        } catch (Exception e) {
            return ToolResult.failed("图片预览生成失败：" + e.getMessage(), "EDIT_FAILED", true);
        }
    }
}
