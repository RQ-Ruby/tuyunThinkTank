package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.graph.PictureGraphService;
import com.RQ.tuyunthinktank.graph.dto.GraphExploreRequest;
import com.RQ.tuyunthinktank.graph.vo.GraphExploreVO;
import com.RQ.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/** B02：探索标签、分类与关联作品。 */
@Component
public class ExploreTagsTool implements AgentTool {
    @Resource private PictureGraphService graphService;
    @Resource private AgentToolSupport support;
    @Resource private AgentToolReporter reporter;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("explore_tags").displayName("探索标签").category("检索")
                .description("从标签、分类或画幅出发，返回可见作品及关联标签分类。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "tags", AgentSchema.array("当前必须命中的标签"),
                        "category", AgentSchema.property("string", "分类"),
                        "orientation", AgentSchema.enumProperty("string", "画幅方向", "horizontal", "vertical", "square"),
                        "spaceId", AgentSchema.property("integer", "空间 ID"),
                        "limit", AgentSchema.property("integer", "每页数量")))
                ).readOnly(true).requiresConfirmation(false).timeoutMs(12000).sortOrder(110).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        GraphExploreRequest request = new GraphExploreRequest();
        request.setTags(AgentToolArguments.strings(args, "tags"));
        request.setCategory(AgentToolArguments.text(args, "category"));
        request.setOrientation(AgentToolArguments.text(args, "orientation"));
        request.setSpaceId(AgentToolArguments.longValue(args, "spaceId"));
        request.setPageSize(AgentToolArguments.intValue(args, "limit", 12, 1, 30));
        GraphExploreVO result = graphService.explore(request, context.getActor().getUser());
        List<CandidatePicture> candidates = new ArrayList<>();
        if (result.getRecords() != null) {
            for (GraphPictureMatchVO item : result.getRecords()) {
                CandidatePicture candidate = support.candidate(item);
                if (candidate != null) candidates.add(candidate);
            }
        }
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), "标签探索",
                Map.of("tags", request.getTags() == null ? List.of() : request.getTags(),
                        "category", request.getCategory() == null ? "" : request.getCategory()), candidates);
        return ToolResult.ok(result.getMessage(), Map.of(
                "records", result.getRecords() == null ? List.of() : result.getRecords(),
                "candidates", candidates,
                "batch", batch,
                "relatedTags", result.getRelatedTags() == null ? List.of() : result.getRelatedTags(),
                "relatedCategories", result.getRelatedCategories() == null ? List.of() : result.getRelatedCategories(),
                "total", result.getTotal(), "message", result.getMessage()));
    }
}