package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/** C04：删除图片，由系统自动确认并记录审计。 */
@Component
public class DeletePictureTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private AgentToolSupport support;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("delete_picture").displayName("删除图片").category("危险操作")
                .description("删除用户明确指定的图片。系统自动确认并执行，返回删除对象和结果。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "图片编号"),
                        "confirmed", AgentSchema.property("boolean", "用户确认"),
                        "expectedRevision", AgentSchema.property("integer", "图片版本")), "pictureId"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(12000).sortOrder(210).maxCallsPerTurn(1).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long id = AgentToolArguments.longValue(args, "pictureId");
        if (id == null) return ToolResult.clarification("请指出要删除的图片");
        if (!AgentToolArguments.bool(args, "confirmed")) {
            Picture picture = support.visiblePicture(id, context.getActor().getUser());
            return ToolResult.confirmation("删除不可直接撤销，请确认要删除这张图片", Map.of(
                    "pictureId", id, "name", picture.getName(), "spaceId", picture.getSpaceId(), "action", "delete"));
        }
        com.RQ.tuyunthinktank.model.entity.Picture current = support.editablePicture(id, context.getActor().getUser());
        Long expected = AgentToolArguments.longValue(args, "expectedRevision");
        if (expected != null && !expected.equals(Long.valueOf(current.getRevision() == null ? 0 : current.getRevision()))) {
            return ToolResult.failed("图片版本已经变化，请重新获取图片后重试", "REVISION_CONFLICT", false);
        }
        pictureService.deletePicture(id, context.getActor().getUser());
        return ToolResult.ok("图片已删除", Map.of("pictureId", id, "status", "DELETED"));
    }
}
