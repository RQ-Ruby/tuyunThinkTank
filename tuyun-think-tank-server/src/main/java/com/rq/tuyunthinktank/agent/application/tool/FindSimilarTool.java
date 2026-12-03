package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.application.service.AgentAttachmentService;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.rq.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.rq.tuyunthinktank.agent.infrastructure.storage.AgentLocalMultipartFile;
import com.rq.tuyunthinktank.vector.PictureMatchVO;
import com.rq.tuyunthinktank.vector.PictureSearchService;
import com.rq.tuyunthinktank.vector.SimilarSearchRequest;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A04：按已有图片编号或本次上传附件查找像素语义相似图。 */
@Component
public class FindSimilarTool implements AgentTool {
    @Resource private PictureSearchService searchService;
    @Resource private AgentAttachmentService attachmentService;
    @Resource private AgentToolSupport support;
    @Resource private AgentToolReporter reporter;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("find_similar").displayName("以图找图").category("检索")
                .description("用一张有权查看的图片或本次上传的附件查找画面和构图相近的图片。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "参考图片编号"),
                        "attachmentId", AgentSchema.property("string", "本次上传的附件编号"),
                        "spaceId", AgentSchema.property("integer", "限定搜索空间"),
                        "limit", AgentSchema.property("integer", "最多返回数量")
                ))).readOnly(true).requiresConfirmation(false).timeoutMs(30000).sortOrder(40).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        Long pictureId = AgentToolArguments.longValue(args, "pictureId");
        String attachmentId = AgentToolArguments.text(args, "attachmentId");
        Long spaceId = AgentToolArguments.longValue(args, "spaceId");
        int limit = AgentToolArguments.intValue(args, "limit", 12, 1, 24);
        List<PictureMatchVO> records;
        String source;
        if (pictureId != null) {
            SimilarSearchRequest request = new SimilarSearchRequest();
            request.setPictureId(pictureId); request.setSpaceId(spaceId); request.setCurrent(1); request.setPageSize(limit);
            records = searchService.similarByPicture(request, context.getActor().getUser()).getRecords();
            source = "picture:" + pictureId;
        } else if (attachmentId != null && !attachmentId.isBlank()) {
            AgentAttachment attachment = attachmentService.getOwned(attachmentId, context.getActor().getUserId());
            AgentLocalMultipartFile file = new AgentLocalMultipartFile("file", attachment.getOriginalName(),
                    attachment.getContentType(), java.nio.file.Files.readAllBytes(attachmentService.path(attachment)));
            records = searchService.similarByFile(file, spaceId, 1, limit, context.getActor().getUser()).getRecords();
            source = "attachment:" + attachmentId;
        } else {
            return ToolResult.clarification("请提供要参考的图片编号，或先上传一张参考图");
        }
        List<CandidatePicture> candidates = new ArrayList<>();
        for (PictureMatchVO item : records) {
            if (item != null && item.getPicture() != null) {
                candidates.add(CandidatePicture.builder().pictureId(item.getPicture().getId())
                        .revision(item.getPicture().getRevision()).score(item.getScore())
                        .reason(item.getMatchReason()).picture(item.getPicture()).build());
            }
        }
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), "画面相似候选",
                Map.of("source", source), candidates);
        return ToolResult.ok(candidates.isEmpty() ? "没有找到相似图片" : "已返回画面相似候选",
                Map.of("source", source, "candidates", candidates, "batch", batch));
    }
}