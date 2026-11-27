package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.model.entity.PictureSubmission;
import com.RQ.tuyunthinktank.model.enums.PictureSubmissionStatusEnum;
import com.RQ.tuyunthinktank.service.PictureSubmissionService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** C06：审核员查看待办。 */
@Component
public class ListReviewTasksTool implements AgentTool {
    @Resource private PictureSubmissionService submissionService;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("list_review_tasks").displayName("审核待办").category("审核")
                .description("列出当前审核员的待审核提交。只有系统管理员可用。")
                .inputSchema(AgentSchema.schema(Map.of("limit", AgentSchema.property("integer", "最多返回数量"))))
                .readOnly(true).requiresConfirmation(false).allowedRoles(List.of("ADMIN")).timeoutMs(10000).sortOrder(230).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        if (!context.getActor().isAdmin()) return ToolResult.denied("只有系统管理员可以查看审核待办");
        int limit = AgentToolArguments.intValue(args, "limit", 20, 1, 50);
        List<PictureSubmission> rows = submissionService.lambdaQuery()
                .eq(PictureSubmission::getStatus, PictureSubmissionStatusEnum.PENDING.getValue())
                .orderByAsc(PictureSubmission::getSubmittedAt).last("LIMIT " + limit).list();
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (PictureSubmission row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("submissionId", row.getId()); item.put("pictureId", row.getPictureId());
            item.put("version", row.getVersion()); item.put("submittedAt", row.getSubmittedAt());
            item.put("riskLevel", row.getRiskLevel()); item.put("status", "PENDING");
            tasks.add(item);
        }
        return ToolResult.ok(tasks.isEmpty() ? "当前没有待审核提交" : "已列出待审核提交", Map.of("tasks", tasks));
    }
}