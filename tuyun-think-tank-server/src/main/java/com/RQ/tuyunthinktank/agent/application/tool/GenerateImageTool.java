package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.application.service.AgentImageGenerationService;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/** 使用千问图像模型生成新图，并直接保存为当前用户草稿。 */
@Component
public class GenerateImageTool implements AgentTool {
    @Resource private AgentImageGenerationService generationService;

    @Override
    public ToolDescriptor descriptor() {
        return ToolDescriptor.builder()
                .name("generate_image")
                .displayName("生成图片")
                .category("AI 创作")
                .description("根据文字提示生成新图片，或用参考图做图生图；生成结果自动保存为草稿。只在用户明确要求生成/创作/改图时调用。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "prompt", AgentSchema.property("string", "完整的画面描述、风格、构图和用途"),
                        "mode", AgentSchema.enumProperty("string", "用户选择的创作模式", "standard", "studio", "draft", "transparent", "blend"),
                        "referencePictureId", AgentSchema.property("integer", "可选，参考图片编号")), "prompt"))
                .readOnly(false).requiresConfirmation(false).timeoutMs(150000).sortOrder(175).maxCallsPerTurn(2).build();
    }

    @Override
    public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        String prompt = AgentToolArguments.text(args, "prompt");
        if (prompt == null || prompt.isBlank()) {
            return ToolResult.clarification("请补充要生成的画面内容");
        }
        String mode = AgentToolArguments.text(args, "mode", "standard");
        Long referencePictureId = AgentToolArguments.longValue(args, "referencePictureId");
        if (referencePictureId == null) referencePictureId = context.getPictureId();
        Long spaceId = context.getChat() == null ? null : context.getChat().getContextSpaceId();
        PictureVO picture = generationService.generate(context.getActor().getUser(), prompt, mode, referencePictureId, spaceId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kind", "image_generation");
        data.put("mode", mode);
        data.put("modeLabel", generationService.modeLabel(mode));
        data.put("previewUrl", picture.getUrl());
        data.put("thumbnailUrl", picture.getThumbnailUrl());
        data.put("draftPictureId", picture.getId());
        data.put("draftDetailUrl", "/picture/" + picture.getId());
        data.put("savedToDraft", true);
        return ToolResult.ok("图片已生成并保存为草稿", data);
    }
}
