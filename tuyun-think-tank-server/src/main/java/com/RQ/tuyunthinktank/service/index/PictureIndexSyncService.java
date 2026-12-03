package com.RQ.tuyunthinktank.service.index;

import com.RQ.tuyunthinktank.event.PictureIndexRequestedEvent;
import com.RQ.tuyunthinktank.mapper.PictureIndexSyncMapper;
import com.RQ.tuyunthinktank.model.entity.PictureIndexSync;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 维护图片索引同步任务，并把外部索引刷新推迟到 MySQL 事务提交之后。
 */
@Service
public class PictureIndexSyncService {

    public static final String TARGET_VECTOR = "VECTOR";
    public static final String TARGET_GRAPH = "GRAPH";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    @Resource
    private PictureIndexSyncMapper pictureIndexSyncMapper;

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 在事务提交后请求刷新图片索引。没有事务时立即发布请求。
     */
    public void enqueueAfterCommit(Long pictureId, Integer revision, Collection<String> targets) {
        if (pictureId == null || targets == null || targets.isEmpty()) {
            return;
        }
        final List<String> normalizedTargets = normalizeTargets(targets);
        if (normalizedTargets.isEmpty()) {
            return;
        }
        for (String target : normalizedTargets) {
            pictureIndexSyncMapper.upsertPending(pictureId, target, revision == null ? 0 : revision);
        }
        final Runnable publish = () -> applicationEventPublisher.publishEvent(
                new PictureIndexRequestedEvent(pictureId, revision, normalizedTargets));
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish.run();
                }
            });
        } else {
            publish.run();
        }
    }

    public List<PictureIndexSync> listByPictureId(Long pictureId) {
        if (pictureId == null) {
            return Collections.emptyList();
        }
        return pictureIndexSyncMapper.selectList(new QueryWrapper<PictureIndexSync>()
                .eq("picture_id", pictureId)
                .orderByAsc("target_type"));
    }

    public List<PictureIndexSync> list(String targetType, String status, int limit) {
        QueryWrapper<PictureIndexSync> wrapper = new QueryWrapper<>();
        if (targetType != null && !targetType.trim().isEmpty()) {
            wrapper.eq("target_type", targetType.trim().toUpperCase());
        }
        if (status != null && !status.trim().isEmpty()) {
            wrapper.eq("status", status.trim().toUpperCase());
        }
        wrapper.orderByAsc("update_time").last("LIMIT " + Math.max(1, Math.min(limit, 200)));
        return pictureIndexSyncMapper.selectList(wrapper);
    }

    public PictureIndexSync getByPictureAndTarget(Long pictureId, String targetType) {
        return pictureIndexSyncMapper.selectOne(new QueryWrapper<PictureIndexSync>()
                .eq("picture_id", pictureId)
                .eq("target_type", targetType));
    }

    public List<PictureIndexSync> listByPictureIdsAndTarget(Collection<Long> pictureIds, String targetType) {
        if (pictureIds == null || pictureIds.isEmpty()) {
            return Collections.emptyList();
        }
        return pictureIndexSyncMapper.selectList(new QueryWrapper<PictureIndexSync>()
                .in("picture_id", pictureIds)
                .eq("target_type", targetType));
    }

    public boolean retry(Long id) {
        PictureIndexSync sync = pictureIndexSyncMapper.selectById(id);
        if (sync == null) {
            return false;
        }
        int updated = pictureIndexSyncMapper.upsertPending(sync.getPictureId(), sync.getTargetType(),
                sync.getDesiredRevision());
        if (updated > 0) {
            applicationEventPublisher.publishEvent(new PictureIndexRequestedEvent(
                    sync.getPictureId(), sync.getDesiredRevision(),
                    Collections.singletonList(sync.getTargetType())));
        }
        return updated > 0;
    }

    public boolean markProcessing(Long id, Integer revision) {
        if (id == null || revision == null) {
            return false;
        }
        return pictureIndexSyncMapper.markProcessing(id, revision) > 0;
    }

    public boolean markSuccess(Long id, Integer revision) {
        if (id == null || revision == null) {
            return false;
        }
        if (pictureIndexSyncMapper.markSuccess(id, revision) > 0) {
            return true;
        }
        return pictureIndexSyncMapper.releaseStaleProcessing(id, revision) > 0;
    }

    public boolean markFailure(Long id, Integer revision, Throwable throwable) {
        if (id == null || revision == null) {
            return false;
        }
        String message = throwable == null ? "未知错误" : throwable.getMessage();
        if (message == null) {
            message = throwable.getClass().getSimpleName();
        }
        if (message.length() > 1000) {
            message = message.substring(0, 1000);
        }
        if (pictureIndexSyncMapper.markFailure(id, revision, message) > 0) {
            return true;
        }
        return pictureIndexSyncMapper.releaseStaleProcessing(id, revision) > 0;
    }

    /**
     * 旧任务结束前若已有新修订号到达，重新发布一次当前期望版本。
     */
    public boolean requeueIfPending(Long pictureId, String targetType) {
        PictureIndexSync sync = getByPictureAndTarget(pictureId, targetType);
        if (sync == null || !STATUS_PENDING.equals(sync.getStatus())) {
            return false;
        }
        int desiredRevision = sync.getDesiredRevision() == null ? 0 : sync.getDesiredRevision();
        int processedRevision = sync.getProcessedRevision() == null ? -1 : sync.getProcessedRevision();
        if (processedRevision >= desiredRevision) {
            return false;
        }
        applicationEventPublisher.publishEvent(new PictureIndexRequestedEvent(
                pictureId, desiredRevision, Collections.singletonList(targetType)));
        return true;
    }

    private List<String> normalizeTargets(Collection<String> targets) {
        return targets.stream()
                .filter(item -> item != null && !item.trim().isEmpty())
                .map(item -> item.trim().toUpperCase())
                .filter(item -> TARGET_VECTOR.equals(item) || TARGET_GRAPH.equals(item))
                .distinct()
                .collect(Collectors.toList());
    }

    public static List<String> allTargets() {
        return Arrays.asList(TARGET_VECTOR, TARGET_GRAPH);
    }
}
