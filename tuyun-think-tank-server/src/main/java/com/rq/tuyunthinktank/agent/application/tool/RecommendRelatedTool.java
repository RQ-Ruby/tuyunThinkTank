package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.rq.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.graph.PictureGraphService;
import com.rq.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.rq.tuyunthinktank.graph.vo.GraphRecommendationVO;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** B01：主题相关推荐。 */
@Component
public class RecommendRelatedTool implements AgentTool {
    @Resource private PictureGraphService graphService;
    @Resource private AgentToolSupport support;
    @Resource private AgentToolReporter reporter;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("recommend_related").displayName("主题相关推荐").category("检索")
                .description("根据共同标签推荐同主题作品，分类只作为辅助，不会只因分类相同就推荐。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "源图片编号"),
                        "limit", AgentSchema.property("integer", "返回数量")), "pictureId"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(12000).sortOrder(100).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long pictureId = AgentToolArguments.longValue(args, "pictureId");
        int limit = AgentToolArguments.intValue(args, "limit", 8, 1, 20);
        GraphRecommendationVO result = graphService.recommend(pictureId, limit, context.getActor().getUser());
        List<CandidatePicture> candidates = new ArrayList<>();
        if (result.getRecords() != null) for (GraphPictureMatchVO item : result.getRecords()) {
            CandidatePicture candidate = support.candidate(item); if (candidate != null) candidates.add(candidate);
        }
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), "主题相关候选", Map.of("sourcePictureId", pictureId), candidates);
        return ToolResult.ok(candidates.isEmpty() ? "没有找到主题相关作品" : "已找到主题相关作品",
                Map.of("candidates", candidates, "batch", batch, "message", result.getMessage()));
    }
}