package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/** B08：返回授权详情和下载入口。 */
@Component
public class GetPictureLinkTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("get_picture_link").displayName("获取图片链接").category("图库")
                .description("返回当前账号有权查看图片的详情页和原图链接。收件人打开时仍按自己的权限校验。")
                .inputSchema(AgentSchema.schema(Map.of("pictureId", AgentSchema.property("integer", "图片编号")), "pictureId"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(5000).sortOrder(170).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long id = AgentToolArguments.longValue(args, "pictureId");
        if (id == null) return ToolResult.clarification("请告诉我需要获取链接的图片编号");
        Picture picture = pictureService.getById(id);
        if (picture == null || !permissionService.canView(picture, context.getActor().getUser())) {
            return ToolResult.denied("图片不存在或没有查看权限");
        }
        return ToolResult.ok("已获取图片入口", Map.of(
                "pictureId", id, "detailUrl", "/picture/" + id, "imageUrl", picture.getUrl()));
    }
}