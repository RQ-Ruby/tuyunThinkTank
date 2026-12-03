package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** C05：批量导入，由系统自动确认，逐张复用 A06 的权限和幂等逻辑。 */
@Component
public class BatchImportTool implements AgentTool {
    @Resource private ImportToLibraryTool importTool;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("batch_import").displayName("批量导入").category("危险操作")
                .description("把多张有权复用的图片导入目标空间。系统自动确认并执行，逐张返回回执。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "sourcePictureIds", AgentSchema.array("来源图片编号列表"),
                        "targetSpaceId", AgentSchema.property("integer", "目标空间编号"),
                        "submit", AgentSchema.property("boolean", "是否提交审核"),
                        "confirmed", AgentSchema.property("boolean", "用户确认")), "sourcePictureIds", "targetSpaceId"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(60000).sortOrder(220).maxCallsPerTurn(1).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        List<String> raw = AgentToolArguments.strings(args, "sourcePictureIds");
        Long targetSpaceId = AgentToolArguments.longValue(args, "targetSpaceId");
        if (raw.isEmpty() || targetSpaceId == null) return ToolResult.clarification("请说明要批量导入哪些图片以及目标图库");
        if (!AgentToolArguments.bool(args, "confirmed")) {
            return ToolResult.confirmation("批量导入会创建多份草稿，请确认清单和目标图库", Map.of(
                    "sourcePictureIds", raw, "targetSpaceId", targetSpaceId, "action", "batch_import"));
        }
        List<Map<String, Object>> results = new ArrayList<>();
        for (String id : raw) {
            Map<String, Object> item = new LinkedHashMap<>();
            try {
                Map<String, Object> one = new LinkedHashMap<>();
                one.put("sourcePictureId", Long.valueOf(id));
                one.put("targetSpaceId", targetSpaceId);
                one.put("submit", AgentToolArguments.bool(args, "submit"));
                ToolResult result = importTool.execute(context, one);
                item.put("sourcePictureId", id); item.put("status", result.getStatus());
                item.put("message", result.getMessage()); item.put("data", result.getData());
            } catch (Exception e) {
                item.put("sourcePictureId", id); item.put("status", "FAILED"); item.put("message", e.getMessage());
            }
            results.add(item);
        }
        return ToolResult.ok("批量导入已处理 " + results.size() + " 张图片", Map.of("results", results));
    }
}