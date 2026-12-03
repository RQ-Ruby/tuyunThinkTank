package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.application.service.AgentImageEditService;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentEditTask;
import com.rq.tuyunthinktank.ai.image.DashScopeOutPaintingClient;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentEditTaskMapper;
import com.rq.tuyunthinktank.ai.image.model.GetOutPaintingTaskResponse;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/** C02：查询预览或扩图任务结果。 */
@Component
public class GetEditResultTool implements AgentTool {
    @Resource private AgentImageEditService editService;
    @Resource private DashScopeOutPaintingClient outPaintingClient;
    @Resource private AgentEditTaskMapper taskMapper;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("get_edit_result").displayName("查询编辑结果").category("编辑")
                .description("查询本人图片编辑任务的状态和预览地址。扩图任务会实时查询供应商状态。")
                .inputSchema(AgentSchema.schema(Map.of("taskId", AgentSchema.property("integer", "编辑任务编号")), "taskId"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(30000).sortOrder(190).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long taskId = AgentToolArguments.longValue(args, "taskId");
        AgentEditTask task;
        try { task = editService.getOwned(taskId, context.getActor().getUserId()); }
        catch (Exception e) { return ToolResult.denied("预览任务不存在"); }
        if (task.getExternalTaskId() != null && !"SUCCEEDED".equals(task.getStatus())) {
            try {
                GetOutPaintingTaskResponse response = outPaintingClient.getOutPaintingTask(task.getExternalTaskId());
                if (response.getOutput() != null) {
                    task.setStatus(response.getOutput().getTaskStatus());
                    if (response.getOutput().getOutputImageUrl() != null) task.setPreviewUrl(response.getOutput().getOutputImageUrl());
                    if (response.getOutput().getCode() != null) task.setErrorMessage(response.getOutput().getMessage());
                }
            } catch (Exception e) {
                return ToolResult.failed("查询扩图任务失败", "PROVIDER_ERROR", true);
            }
        }
        taskMapper.updateById(task);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("taskId", task.getId()); data.put("operation", task.getOperation());
        data.put("status", task.getStatus()); data.put("previewUrl", task.getPreviewUrl());
        data.put("errorMessage", task.getErrorMessage());
        return ToolResult.ok("已查询编辑任务", data);
    }
}