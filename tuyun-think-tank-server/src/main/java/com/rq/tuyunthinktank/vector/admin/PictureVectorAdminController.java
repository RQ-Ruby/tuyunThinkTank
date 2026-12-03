package com.rq.tuyunthinktank.vector.admin;

import com.rq.tuyunthinktank.annotation.AuthCheck;
import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.ResultUtils;
import com.rq.tuyunthinktank.constant.UserConstant;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.PictureIndexSync;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.index.PictureIndexSyncService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.vector.PictureVectorProperties;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 三期向量索引管理接口。
 */
@RestController
@RequestMapping("/admin/vector")
public class PictureVectorAdminController {

    @Resource
    private PictureService pictureService;

    @Resource
    private PictureIndexSyncService pictureIndexSyncService;

    @Resource
    private PictureVectorProperties pictureVectorProperties;

    @PostMapping("/list")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<VectorIndexVO>> list(@RequestBody VectorIndexQueryRequest request) {
        long current = request == null || request.getCurrent() <= 0 ? 1 : request.getCurrent();
        int pageSize = request == null || request.getPageSize() <= 0 ? 10 : Math.min(request.getPageSize(), 200);
        QueryWrapper<Picture> wrapper = new QueryWrapper<>();
        if (request != null && request.getSpaceId() != null) {
            wrapper.eq("spaceId", request.getSpaceId());
        }
        if (request != null && request.getSearchText() != null && !request.getSearchText().trim().isEmpty()) {
            String keyword = request.getSearchText().trim();
            wrapper.and(q -> q.like("name", keyword).or().like("introduction", keyword));
        }
        wrapper.orderByDesc("updateTime");
        Page<Picture> picturePage = pictureService.page(new Page<>(current, pageSize), wrapper);
        List<Long> pictureIds = picturePage.getRecords().stream().map(Picture::getId).toList();
        Map<Long, PictureIndexSync> syncMap = pictureIndexSyncService
                .listByPictureIdsAndTarget(pictureIds, PictureIndexSyncService.TARGET_VECTOR).stream()
                .collect(java.util.stream.Collectors.toMap(PictureIndexSync::getPictureId, sync -> sync, (left, right) -> left));
        List<VectorIndexVO> records = new ArrayList<>();
        for (Picture picture : picturePage.getRecords()) {
            PictureIndexSync sync = syncMap.get(picture.getId());
            String status = sync == null ? "MISSING" : sync.getStatus();
            if (request != null && request.getStatus() != null && !request.getStatus().trim().isEmpty()
                    && !request.getStatus().equalsIgnoreCase(status)) {
                continue;
            }
            VectorIndexVO vo = new VectorIndexVO();
            vo.setId(sync == null ? null : sync.getId());
            vo.setPictureId(picture.getId());
            vo.setPicture(PictureVO.objToVo(picture));
            vo.setSpaceId(picture.getSpaceId());
            vo.setRevision(picture.getRevision());
            vo.setStatus(status);
            vo.setError(sync == null ? null : sync.getErrorMessage());
            vo.setModelVersion(pictureVectorProperties.getModelVersion());
            vo.setUpdatedAt(sync == null ? picture.getUpdateTime() : sync.getUpdateTime());
            vo.setCreateTime(sync == null ? picture.getCreateTime() : sync.getCreateTime());
            records.add(vo);
        }
        Page<VectorIndexVO> result = new Page<>(current, pageSize, picturePage.getTotal());
        result.setRecords(records);
        return ResultUtils.success(result);
    }

    @PostMapping("/reindex")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> reindex(@RequestBody(required = false) VectorIndexBatchRequest request) {
        List<Long> pictureIds = new ArrayList<>();
        if (request != null && request.getPictureId() != null) {
            pictureIds.add(request.getPictureId());
        }
        if (request != null && request.getPictureIds() != null) {
            pictureIds.addAll(request.getPictureIds());
        }
        if (pictureIds.isEmpty()) {
            List<Picture> pictures = pictureService.lambdaQuery()
                    .orderByDesc(Picture::getUpdateTime)
                    .last("LIMIT 5000")
                    .list();
            for (Picture picture : pictures) {
                pictureIndexSyncService.enqueueAfterCommit(picture.getId(), picture.getRevision(),
                        Collections.singletonList(PictureIndexSyncService.TARGET_VECTOR));
            }
            return ResultUtils.success(Boolean.TRUE);
        }
        enqueueExistingPictures(pictureIds);
        return ResultUtils.success(Boolean.TRUE);
    }

    private void enqueueExistingPictures(List<Long> pictureIds) {
        if (pictureIds == null || pictureIds.isEmpty()) return;
        List<Long> uniqueIds = pictureIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, Picture> pictureMap = new java.util.LinkedHashMap<>();
        for (int start = 0; start < uniqueIds.size(); start += 500) {
            int end = Math.min(start + 500, uniqueIds.size());
            for (Picture picture : pictureService.listByIds(uniqueIds.subList(start, end))) {
                pictureMap.put(picture.getId(), picture);
            }
        }
        for (Long pictureId : pictureIds) {
            Picture picture = pictureMap.get(pictureId);
            if (picture != null) {
                pictureIndexSyncService.enqueueAfterCommit(pictureId, picture.getRevision(),
                        Collections.singletonList(PictureIndexSyncService.TARGET_VECTOR));
            }
        }
    }
    @PostMapping("/retry")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> retry(@RequestBody VectorIndexBatchRequest request) {
        if (request == null) {
            return ResultUtils.success(Boolean.FALSE);
        }
        List<Long> pictureIds = new ArrayList<>();
        if (request.getPictureId() != null) {
            pictureIds.add(request.getPictureId());
        }
        if (request.getPictureIds() != null) {
            pictureIds.addAll(request.getPictureIds());
        }
        enqueueExistingPictures(pictureIds);
        return ResultUtils.success(Boolean.TRUE);
    }
}
