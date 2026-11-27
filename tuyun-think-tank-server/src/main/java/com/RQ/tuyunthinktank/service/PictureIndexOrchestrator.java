package com.RQ.tuyunthinktank.service;

import com.RQ.tuyunthinktank.event.PictureIndexRequestedEvent;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.graph.PictureGraphException;
import com.RQ.tuyunthinktank.graph.PictureGraphService;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.PictureIndexSync;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.vector.PictureVectorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 在事务提交后独立刷新图片向量索引和 Neo4j 图谱。
 */
@Slf4j
@Service
public class PictureIndexOrchestrator {

    @Resource
    private PictureService pictureService;

    @Resource
    private PictureIndexSyncService pictureIndexSyncService;

    @Resource
    private PictureVectorService pictureVectorService;

    @Resource
    private PictureGraphService pictureGraphService;

    @Async("pictureIndexExecutor")
    @EventListener
    public void onPictureIndexRequested(PictureIndexRequestedEvent event) {
        if (event == null || event.getPictureId() == null) {
            return;
        }
        for (String target : event.getTargets()) {
            processTarget(event.getPictureId(), event.getRevision(), target);
        }
    }

    private void processTarget(Long pictureId, Integer revision, String target) {
        PictureIndexSync sync = pictureIndexSyncService.getByPictureAndTarget(pictureId, target);
        if (sync == null) {
            return;
        }
        int desiredRevision = sync.getDesiredRevision() == null ? 0 : sync.getDesiredRevision();
        int processedRevision = sync.getProcessedRevision() == null ? -1 : sync.getProcessedRevision();
        if (PictureIndexSyncService.STATUS_SUCCESS.equals(sync.getStatus())
                && processedRevision >= desiredRevision) {
            return;
        }
        pictureIndexSyncService.markProcessing(sync.getId());
        try {
            Picture picture = pictureService.getById(pictureId);
            boolean published = isPublished(picture);
            if (PictureIndexSyncService.TARGET_VECTOR.equals(target)) {
                if (published) {
                    pictureVectorService.indexPicture(picture);
                } else {
                    pictureVectorService.deletePictureVector(pictureId);
                }
            } else if (PictureIndexSyncService.TARGET_GRAPH.equals(target)) {
                if (published) {
                    pictureGraphService.syncPicture(picture);
                } else {
                    pictureGraphService.removePicture(pictureId);
                }
            } else {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "未知索引目标：" + target);
            }
            pictureIndexSyncService.markSuccess(sync.getId());
        } catch (PictureGraphException e) {
            log.warn("图谱索引同步失败，pictureId={}, revision={}", pictureId, desiredRevision, e);
            pictureIndexSyncService.markFailure(sync.getId(), e);
        } catch (BusinessException e) {
            log.warn("图片索引同步失败，pictureId={}, revision={}, target={}", pictureId, desiredRevision, target, e);
            pictureIndexSyncService.markFailure(sync.getId(), e);
        } catch (Exception e) {
            log.error("图片索引同步异常，pictureId={}, revision={}, target={}", pictureId, desiredRevision, target, e);
            pictureIndexSyncService.markFailure(sync.getId(), e);
        }
    }

    private boolean isPublished(Picture picture) {
        return picture != null
                && !Integer.valueOf(1).equals(picture.getIsDraft())
                && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
    }
}
