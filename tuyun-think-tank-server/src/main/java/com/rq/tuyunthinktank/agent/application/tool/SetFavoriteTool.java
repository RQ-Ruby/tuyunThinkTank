package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.service.PictureFavoriteService;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/** B04：收藏或取消收藏。 */
@Component
public class SetFavoriteTool implements AgentTool {
    @Resource private PictureFavoriteService favoriteService;
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("set_favorite").displayName("设置收藏").category("写入")
                .description("收藏或取消收藏一张当前账号有权查看的图片，重复操作结果一致。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "pictureId", AgentSchema.property("integer", "图片编号"),
                        "favorite", AgentSchema.property("boolean", "true 收藏，false 取消")), "pictureId", "favorite"))
                .readOnly(false).requiresConfirmation(true).timeoutMs(8000).sortOrder(130).maxCallsPerTurn(4).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        Long id = AgentToolArguments.longValue(args, "pictureId");
        Picture picture = pictureService.getById(id);
        if (picture == null || !permissionService.canView(picture, context.getActor().getUser())) {
            return ToolResult.denied("图片不存在或没有查看权限");
        }
        if (Integer.valueOf(1).equals(picture.getIsDraft())
                || !Integer.valueOf(1).equals(picture.getReviewStatus())) {
            return ToolResult.denied("草稿或未审核图片不能收藏");
        }
        boolean favorite = AgentToolArguments.bool(args, "favorite");
        boolean changed = favorite ? favoriteService.addFavorite(id, context.getActor().getUserId())
                : favoriteService.removeFavorite(id, context.getActor().getUserId());
        return ToolResult.ok(favorite ? "已收藏这张图片" : "已取消收藏",
                Map.of("pictureId", id, "favorite", favorite, "changed", changed));
    }
}
