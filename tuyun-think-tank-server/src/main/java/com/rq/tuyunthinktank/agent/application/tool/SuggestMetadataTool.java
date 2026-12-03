package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.ai.vision.VisionAiClient;
import com.rq.tuyunthinktank.ai.vision.model.PictureRecognitionResult;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/** B06：用多模态模型生成标签、简介和分类建议，不自动保存。 */
@Component
public class SuggestMetadataTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Resource private VisionAiClient visionAiClient;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("suggest_metadata").displayName("生成图片资料").category("AI")
                .description("根据图片内容生成标签、简介和分类建议。只有用户明确要求保存时才调用 edit_metadata。")
                .inputSchema(AgentSchema.schema(Map.of("pictureId", AgentSchema.property("integer", "图片编号")), "pictureId"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(60000).sortOrder(150).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long id = AgentToolArguments.longValue(args, "pictureId");
        if (id == null) return ToolResult.clarification("请告诉我需要分析哪张图片");
        Picture picture = pictureService.getById(id);
        if (picture == null || !permissionService.canView(picture, context.getActor().getUser())) {
            return ToolResult.denied("图片不存在或没有查看权限");
        }
        PictureRecognitionResult result = visionAiClient.recognizePicture(picture.getUrl());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pictureId", id);
        data.put("description", result.getDescription());
        data.put("tags", result.getTags());
        data.put("category", result.getCategory());
        return ToolResult.ok("已生成资料建议，尚未保存", data);
    }
}