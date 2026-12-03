package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.rq.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.PictureFavorite;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.PictureFavoriteService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** B03：查询自己的上传、草稿或收藏。 */
@Component
public class ListMyPicturesTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private PictureFavoriteService favoriteService;
    @Resource private PicturePermissionService permissionService;
    @Resource private AgentToolSupport support;
    @Resource private AgentToolReporter reporter;
    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("list_my_pictures").displayName("我的图片").category("图库")
                .description("列出当前用户自己的上传、草稿或收藏图片。草稿请求必须使用 drafts。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "type", AgentSchema.enumProperty("string", "列表类型", "uploads", "drafts", "favorites"),
                        "days", AgentSchema.property("integer", "最近天数，可选"),
                        "limit", AgentSchema.property("integer", "最多返回数量")))
                ).readOnly(true).requiresConfirmation(false).timeoutMs(12000).sortOrder(120).build();
    }
    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        User user = context.getActor().getUser();
        String type = AgentToolArguments.text(args, "type", "uploads");
        int limit = AgentToolArguments.intValue(args, "limit", 12, 1, 30);
        int days = AgentToolArguments.intValue(args, "days", 0, 0, 3650);
        List<Picture> pictures = new ArrayList<>();
        if ("favorites".equalsIgnoreCase(type)) {
            List<PictureFavorite> favorites = favoriteService.lambdaQuery().eq(PictureFavorite::getUserId, user.getId())
                    .orderByDesc(PictureFavorite::getCreateTime).last("LIMIT " + limit).list();
            for (PictureFavorite favorite : favorites) {
                Picture picture = pictureService.getById(favorite.getPictureId());
                if (picture != null && permissionService.canView(picture, user)) pictures.add(picture);
            }
        } else {
            var query = pictureService.lambdaQuery().eq(Picture::getUserId, user.getId()).orderByDesc(Picture::getUpdateTime);
            if ("drafts".equalsIgnoreCase(type)) query.eq(Picture::getIsDraft, 1);
            if (days > 0) query.ge(Picture::getUpdateTime, new java.util.Date(System.currentTimeMillis() - days * 86400000L));
            for (Picture picture : query.last("LIMIT " + limit).list()) {
                if (permissionService.canView(picture, user)) pictures.add(picture);
            }
        }
        String label = "favorites".equalsIgnoreCase(type) ? "收藏" : "drafts".equalsIgnoreCase(type) ? "草稿" : "上传";
        String batchTitle = "favorites".equalsIgnoreCase(type) ? "我的收藏" : "drafts".equalsIgnoreCase(type) ? "我的草稿" : "我的图片";
        List<CandidatePicture> candidates = new ArrayList<>();
        for (Picture picture : pictures) candidates.add(support.candidate(picture, null, "我的" + label));
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), batchTitle, Map.of("type", type), candidates);
        return ToolResult.ok(pictures.isEmpty() ? "没有找到" + batchTitle : "已找到" + batchTitle, Map.of("candidates", candidates, "batch", batch));
    }
}