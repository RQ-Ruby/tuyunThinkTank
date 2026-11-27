package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.vector.KeywordSearchRequest;
import com.RQ.tuyunthinktank.vector.PictureMatchVO;
import com.RQ.tuyunthinktank.vector.PictureSearchService;
import com.RQ.tuyunthinktank.vector.SemanticSearchRequest;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A03：按关键词或画面语义搜索图片。 */
@Component
public class SearchPicturesTool implements AgentTool {
    @Resource private PictureSearchService searchService;
    @Resource private AgentToolSupport support;
    @Resource private com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter reporter;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("search_pictures").displayName("搜索图片").category("检索")
                .description("按标题、标签、简介做关键词搜索，或按画面描述做多模态语义搜索。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "query", AgentSchema.property("string", "搜索词或中文画面描述"),
                        "mode", AgentSchema.enumProperty("string", "搜索方式", "keyword", "semantic"),
                        "spaceId", AgentSchema.property("integer", "限定空间 ID"),
                        "limit", AgentSchema.property("integer", "最多返回数量")
                ), "query")).readOnly(true).requiresConfirmation(false).timeoutMs(15000).sortOrder(30).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        String query = AgentToolArguments.text(args, "query");
        if (query == null || query.isBlank()) return ToolResult.clarification("请告诉我想搜索的作品名或画面描述");
        String mode = AgentToolArguments.text(args, "mode", "keyword");
        Long spaceId = AgentToolArguments.longValue(args, "spaceId");
        int limit = AgentToolArguments.intValue(args, "limit", 12, 1, 30);
        List<? extends PictureMatchVO> records;
        if ("semantic".equalsIgnoreCase(mode)) {
            SemanticSearchRequest request = new SemanticSearchRequest();
            request.setQuery(query); request.setSpaceId(spaceId); request.setCurrent(1); request.setPageSize(limit);
            records = searchService.semanticSearch(request, context.getActor().getUser()).getRecords();
        } else {
            KeywordSearchRequest request = new KeywordSearchRequest();
            request.setKeyword(query); request.setSearchText(query); request.setSpaceId(spaceId);
            request.setCurrent(1); request.setPageSize(limit);
            records = searchService.keywordSearch(request, context.getActor().getUser()).getRecords();
        }
        List<CandidatePicture> candidates = new ArrayList<>();
        for (PictureMatchVO item : records) {
            if (item != null && item.getPicture() != null) {
                CandidatePicture candidate = CandidatePicture.builder()
                        .pictureId(item.getPicture().getId()).revision(item.getPicture().getRevision())
                        .score(support.normalizeScore(item.getScore())).reason(item.getMatchReason()).picture(item.getPicture()).build();
                candidates.add(candidate);
            }
        }
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(),
                "semantic".equalsIgnoreCase(mode) ? "画面语义匹配" : "关键词匹配",
                Map.of("query", query, "mode", mode, "spaceId", spaceId == null ? 0 : spaceId), candidates);
        return ToolResult.ok(candidates.isEmpty() ? "没有找到匹配图片" : "已找到匹配图片",
                Map.of("query", query, "mode", mode, "candidates", candidates, "batch", batch));
    }
}