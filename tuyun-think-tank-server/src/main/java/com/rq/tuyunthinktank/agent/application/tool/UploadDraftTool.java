package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.application.service.AgentAttachmentService;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.rq.tuyunthinktank.agent.infrastructure.storage.AgentLocalMultipartFile;
import com.rq.tuyunthinktank.model.dto.picture.PictureUploadRequest;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/** B05：用本次附件或允许的图片链接创建目标空间草稿。 */
@Component
public class UploadDraftTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private AgentAttachmentService attachmentService;
    @Resource private AgentToolSupport support;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("upload_draft").displayName("创建图片草稿").category("写入")
                .description("把本次上传的附件或图片链接保存为目标空间的草稿，不会直接发布。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "attachmentId", AgentSchema.property("string", "本次附件编号"),
                        "url", AgentSchema.property("string", "可访问的图片链接"),
                        "targetSpaceId", AgentSchema.property("integer", "目标空间编号"),
                        "name", AgentSchema.property("string", "图片名称")), "targetSpaceId"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(30000).sortOrder(140).maxCallsPerTurn(3).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        Long targetSpaceId = AgentToolArguments.longValue(args, "targetSpaceId");
        if (targetSpaceId == null || !support.canUpload(targetSpaceId, context.getActor().getUser())) {
            return ToolResult.denied("目标空间没有上传权限");
        }
        PictureUploadRequest request = new PictureUploadRequest();
        request.setSpaceId(targetSpaceId);
        request.setPicName(AgentToolArguments.text(args, "name"));
        Object upload;
        String attachmentId = AgentToolArguments.text(args, "attachmentId");
        if (attachmentId != null && !attachmentId.isBlank()) {
            AgentAttachment attachment = attachmentService.getOwned(attachmentId, context.getActor().getUserId());
            upload = new AgentLocalMultipartFile("file", attachment.getOriginalName(), attachment.getContentType(),
                    Files.readAllBytes(attachmentService.path(attachment)));
        } else {
            String url = AgentToolArguments.text(args, "url");
            if (url == null || url.isBlank()) return ToolResult.clarification("请上传图片附件或提供图片链接");
            upload = url;
        }
        PictureVO picture = pictureService.uploadPicture(upload, request, context.getActor().getUser());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pictureId", picture.getId());
        data.put("spaceId", picture.getSpaceId());
        data.put("status", picture.getIsDraft() != null && picture.getIsDraft() == 1 ? "DRAFT" : "PENDING_REVIEW");
        data.put("name", picture.getName());
        return ToolResult.ok("已在目标空间创建草稿", data);
    }
}
