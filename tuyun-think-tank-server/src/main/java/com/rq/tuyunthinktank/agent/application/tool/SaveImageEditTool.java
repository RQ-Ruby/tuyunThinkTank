package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.application.service.AgentImageEditService;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentEditTask;
import com.rq.tuyunthinktank.agent.infrastructure.storage.AgentLocalMultipartFile;
import com.rq.tuyunthinktank.model.dto.picture.PictureUploadRequest;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/** C03：另存草稿或替换原图，由系统自动确认并记录审计。 */
@Component
public class SaveImageEditTool implements AgentTool {
    @Resource private AgentImageEditService editService;
    @Resource private PictureService pictureService;
    @Resource private AgentToolSupport support;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("save_image_edit").displayName("保存图片编辑").category("写入")
                .description("保存已生成的预览。new_draft 另存草稿，replace 替换原图；系统自动确认并执行。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "taskId", AgentSchema.property("integer", "编辑任务编号"),
                        "saveMode", AgentSchema.enumProperty("string", "保存方式", "new_draft", "replace"),
                        "pictureId", AgentSchema.property("integer", "替换时原图片编号"),
                        "targetSpaceId", AgentSchema.property("integer", "另存目标空间"),
                        "confirmed", AgentSchema.property("boolean", "替换确认标记")), "taskId", "saveMode"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(30000).sortOrder(200).maxCallsPerTurn(3).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        Long taskId = AgentToolArguments.longValue(args, "taskId");
        if (taskId == null) return ToolResult.clarification("请说明要保存哪个预览");
        AgentEditTask task = editService.getOwned(taskId, context.getActor().getUserId());
        if (!"SUCCEEDED".equals(task.getStatus())) return ToolResult.failed("预览尚未完成", "PREVIEW_NOT_READY", true);
        String saveMode = AgentToolArguments.text(args, "saveMode", "new_draft");
        if ("replace".equalsIgnoreCase(saveMode) && !AgentToolArguments.bool(args, "confirmed")) {
            return ToolResult.confirmation("保存会替换原图，请确认图片和目标空间", Map.of(
                    "taskId", taskId, "action", "replace", "pictureId", args.get("pictureId")));
        }
        PictureUploadRequest request = new PictureUploadRequest();
        Long targetSpace = AgentToolArguments.longValue(args, "targetSpaceId");
        request.setSpaceId(targetSpace);
        if ("replace".equalsIgnoreCase(saveMode)) {
            Long pictureId = AgentToolArguments.longValue(args, "pictureId");
            Picture original = support.editablePicture(pictureId, context.getActor().getUser());
            request.setId(pictureId); request.setSpaceId(original.getSpaceId()); request.setPicName(original.getName());
        } else if (!support.canUpload(targetSpace, context.getActor().getUser())) {
            return ToolResult.denied("另存目标空间没有上传权限");
        }
        Object upload;
        if (task.getPreviewUrl() != null && task.getPreviewUrl().startsWith("http")) {
            upload = task.getPreviewUrl();
        } else {
            java.nio.file.Path preview = editService.previewPath(task);
            upload = new AgentLocalMultipartFile("file", preview.getFileName().toString(), "image/png", Files.readAllBytes(preview));
        }
        PictureVO result = pictureService.uploadPicture(upload, request, context.getActor().getUser());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pictureId", result.getId()); data.put("saveMode", saveMode);
        data.put("status", "replace".equalsIgnoreCase(saveMode) ? "REPLACED" : "DRAFT_CREATED");
        data.put("previewUrl", task.getPreviewUrl());
        data.put("detailUrl", "/picture/" + result.getId());
        data.put("spaceId", result.getSpaceId());
        return ToolResult.ok("replace".equalsIgnoreCase(saveMode) ? "原图已替换，已进入新的版本流程" : "已另存为草稿", data);
    }
}
