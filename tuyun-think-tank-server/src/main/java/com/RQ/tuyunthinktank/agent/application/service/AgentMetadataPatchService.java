package com.RQ.tuyunthinktank.agent.application.service;

import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.agent.application.tool.AgentToolArguments;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.index.PictureIndexSyncService;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** Agent 局部资料更新：只写用户明确点名的字段，不改变发布状态。 */
@Service
public class AgentMetadataPatchService {
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Resource private PictureIndexSyncService indexSyncService;

    @Transactional(rollbackFor = Exception.class)
    public void patch(Long pictureId, Map<String, Object> args, User user) {
        Picture picture = pictureService.lambdaQuery().eq(Picture::getId, pictureId).last("FOR UPDATE").one();
        if (picture == null) throw new IllegalArgumentException("图片不存在");
        permissionService.assertCanEdit(picture, user);
        int oldRevision = picture.getRevision() == null ? 0 : picture.getRevision();
        LambdaUpdateWrapper<Picture> update = new LambdaUpdateWrapper<Picture>()
                .eq(Picture::getId, pictureId).eq(Picture::getRevision, oldRevision)
                .set(Picture::getRevision, oldRevision + 1).set(Picture::getEditTime, new Date());
        if (args.containsKey("name")) update.set(Picture::getName, AgentToolArguments.text(args, "name"));
        if (args.containsKey("introduction")) update.set(Picture::getIntroduction, AgentToolArguments.text(args, "introduction"));
        if (args.containsKey("category")) update.set(Picture::getCategory, AgentToolArguments.text(args, "category"));
        if (args.containsKey("tags")) {
            List<String> tags = AgentToolArguments.strings(args, "tags");
            update.set(Picture::getTags, JSONUtil.toJsonStr(tags));
        }
        boolean changed = pictureService.update(update);
        if (!changed) throw new IllegalStateException("图片版本已变化，请重新读取后再修改");
        pictureService.invalidatePictureDetailCache(pictureId);
        pictureService.invalidatePictureListCache();
        indexSyncService.enqueueAfterCommit(pictureId, oldRevision + 1,
                Collections.singletonList(PictureIndexSyncService.TARGET_GRAPH));
    }
}