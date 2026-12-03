package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.application.service.AgentMetadataPatchService;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/** B07：只修改用户点名的图片元数据字段。 */
@Component
public class EditMetadataTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private AgentToolSupport support;
    @Resource private AgentMetadataPatchService patchService;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("edit_metadata").displayName("编辑图片资料").category("写入")
                .description("修改图片名称、简介、标签或分类。只传入用户明确要求修改的字段。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "图片编号"),
                        "name", AgentSchema.property("string", "新名称"),
                        "introduction", AgentSchema.property("string", "新简介"),
                        "category", AgentSchema.property("string", "新分类"),
                        "tags", AgentSchema.array("新标签列表")), "pictureId"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(15000).sortOrder(160).maxCallsPerTurn(4).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long id = AgentToolArguments.longValue(args, "pictureId");
        if (id == null) return ToolResult.clarification("请说明要修改哪张图片");
        Picture picture = support.editablePicture(id, context.getActor().getUser());
        patchService.patch(id, args, context.getActor().getUser());
        Picture updated = pictureService.getById(id);
        return ToolResult.ok("图片资料已保存", Map.of("pictureId", id, "name", updated == null ? "" : updated.getName()));
    }
}
