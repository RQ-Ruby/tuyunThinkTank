package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.graph.PictureGraphService;
import com.RQ.tuyunthinktank.graph.dto.GraphSearchRequest;
import com.RQ.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.RQ.tuyunthinktank.graph.vo.GraphSearchResultVO;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A02：按标签、分类、画幅和空间查找图片。 */
@Component
public class SearchByAttributesTool implements AgentTool {
    @Resource private PictureGraphService graphService;
    @Resource private AgentToolSupport support;
    @Resource private com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter reporter;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("search_by_attributes").displayName("按属性找图").category("检索")
                .description("按标签、分类、画幅方向和空间检索当前账号有权查看的图片。多个标签按同时满足处理。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "tags", AgentSchema.array("必须同时匹配的标签名称"),
                        "category", AgentSchema.property("string", "分类名称"),
                        "orientation", AgentSchema.enumProperty("string", "画幅方向", "horizontal", "vertical", "square"),
                        "spaceId", AgentSchema.property("integer", "空间 ID，可不填"),
                        "limit", AgentSchema.property("integer", "最多返回数量，默认 12")
                ))).readOnly(true).requiresConfirmation(false).timeoutMs(15000).sortOrder(20).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        GraphSearchRequest request = new GraphSearchRequest();
        request.setTags(AgentToolArguments.strings(args, "tags"));
        request.setCategory(AgentToolArguments.text(args, "category"));
        request.setOrientation(AgentToolArguments.text(args, "orientation"));
        request.setSpaceId(AgentToolArguments.longValue(args, "spaceId"));
        request.setLimit(AgentToolArguments.intValue(args, "limit", 12, 1, 30));
        GraphSearchResultVO result = graphService.searchByAttributes(request, context.getActor().getUser());
        List<CandidatePicture> candidates = new ArrayList<>();
        if (result.getRecords() != null) {
            for (GraphPictureMatchVO item : result.getRecords()) {
                CandidatePicture candidate = support.candidate(item);
                if (candidate != null) candidates.add(candidate);
            }
        }
        Map<String, Object> scope = new LinkedHashMap<>();
        scope.put("tags", request.getTags()); scope.put("category", request.getCategory());
        scope.put("orientation", request.getOrientation()); scope.put("spaceId", request.getSpaceId());
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), "按属性匹配的图片", scope, candidates);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("candidates", candidates);
        data.put("batch", batch);
        data.put("message", result.getMessage());
        return ToolResult.ok(result.getRecords() == null || result.getRecords().isEmpty() ? "没有找到同时满足条件的图片" : "已找到匹配图片", data);
    }
}