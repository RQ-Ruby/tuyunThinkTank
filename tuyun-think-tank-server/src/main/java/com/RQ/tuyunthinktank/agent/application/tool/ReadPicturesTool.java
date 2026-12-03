package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.ai.vision.VisionAiClient;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A05：按候选编号读取授权预览和比较资料。 */
@Component
public class ReadPicturesTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Resource private AgentToolSupport support;
    @Resource private AgentToolReporter reporter;
    @Resource private VisionAiClient visionAiClient;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("read_pictures").displayName("查看图片").category("检索")
                .description("读取候选图片的授权预览、标题、标签、简介、尺寸和详情链接，用于比较多张图片。")
                .inputSchema(AgentSchema.schema(Map.of("pictureIds", AgentSchema.array("图片编号列表，最多 8 张"), "question", AgentSchema.property("string", "需要模型比较图片的具体问题")), "pictureIds"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(60000).sortOrder(50).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        List<String> rawIds = AgentToolArguments.strings(args, "pictureIds");
        List<Long> ids = new ArrayList<>();
        for (String raw : rawIds) {
            try { ids.add(Long.valueOf(raw)); } catch (NumberFormatException ignored) { }
        }
        if (ids.isEmpty()) return ToolResult.clarification("请提供要查看的图片编号");
        List<Map<String, Object>> pictures = new ArrayList<>();
        List<CandidatePicture> candidates = new ArrayList<>();
        for (Long id : ids.subList(0, Math.min(ids.size(), 8))) {
            Picture picture = pictureService.getById(id);
            if (picture == null || !permissionService.canView(picture, context.getActor().getUser())) continue;
            pictures.add(support.snapshot(picture));
            candidates.add(support.candidate(picture, null, "用户要求查看的图片"));
        }
        if (pictures.isEmpty()) return ToolResult.denied("这些图片不存在或没有查看权限");
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), "已读取的图片", Map.of(), candidates);
        String question = AgentToolArguments.text(args, "question");
        String visualAnalysis = null;
        if (question != null && !question.isBlank() && pictures.size() > 1) {
            List<String> urls = new ArrayList<>();
            for (Map<String, Object> picture : pictures) urls.add(String.valueOf(picture.get("url")));
            visualAnalysis = visionAiClient.answerAboutPictures(urls, question);
        }
        Map<String, Object> data = new LinkedHashMap<>(); data.put("pictures", pictures); data.put("batch", batch); data.put("visualAnalysis", visualAnalysis);
        return ToolResult.ok("已读取 " + pictures.size() + " 张图片", data);
    }
}
