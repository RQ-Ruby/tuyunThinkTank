package com.RQ.tuyunthinktank.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.api.vision.VisionAiApi;
import com.RQ.tuyunthinktank.api.vision.model.PictureSafetyResult;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.mapper.PictureMapper;
import com.RQ.tuyunthinktank.mapper.PictureSubmissionMapper;
import com.RQ.tuyunthinktank.model.dto.picture.PictureReviewRequest;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.PictureSubmission;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.enums.PictureDetectionStatusEnum;
import com.RQ.tuyunthinktank.model.enums.PictureRiskLevelEnum;
import com.RQ.tuyunthinktank.model.enums.PictureSubmissionStatusEnum;
import com.RQ.tuyunthinktank.model.vo.PictureSubmissionVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureSubmissionService;
import com.RQ.tuyunthinktank.service.PictureIndexSyncService;
import com.RQ.tuyunthinktank.service.UserService;
import com.RQ.tuyunthinktank.review.application.event.PictureReviewedEvent;
import com.RQ.tuyunthinktank.review.application.event.PictureSubmittedEvent;
import com.RQ.tuyunthinktank.review.application.service.PictureReviewWorkflowCoordinator;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * description: 图片提交版本与审核流转服务实现
 *
 * @author richdu
 * @date 2026/11/27 15:34
 */
@Slf4j
@Service
public class PictureSubmissionServiceImpl extends ServiceImpl<PictureSubmissionMapper, PictureSubmission>
        implements PictureSubmissionService {

    @Resource
    private PictureMapper pictureMapper;

    @Resource
    private PicturePermissionService picturePermissionService;

    @Resource
    private UserService userService;

    @Resource
    private VisionAiApi visionAiApi;

    @Resource
    private PictureIndexSyncService pictureIndexSyncService;

    @Resource
    private PictureReviewWorkflowCoordinator pictureReviewWorkflowCoordinator;

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * name: 创建图片提交记录
     * description: 锁定图片行后分配递增轮次，并把旧待审记录标记为已替代
     *
     * @author richdu
     * @date 2026/11/27 15:34
     * @param picture 图片信息
     * @param requestId 提交幂等键
     * @param submitter 提交人
     * @return {@link PictureSubmission}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PictureSubmission submitPicture(Picture picture, String requestId, User submitter) {
        ThrowUtils.throwIf(picture == null || picture.getId() == null, ErrorCode.PARAMS_ERROR, "图片不能为空");
        ThrowUtils.throwIf(submitter == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(requestId), ErrorCode.PARAMS_ERROR, "提交幂等键不能为空");
        ThrowUtils.throwIf(requestId.length() > 64, ErrorCode.PARAMS_ERROR, "提交幂等键过长");

        Picture lockedPicture = lockPicture(picture.getId());
        ThrowUtils.throwIf(lockedPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        picturePermissionService.assertCanEdit(lockedPicture, submitter);
        PictureSubmission duplicated = this.lambdaQuery()
                .eq(PictureSubmission::getPictureId, lockedPicture.getId())
                .eq(PictureSubmission::getRequestId, requestId)
                .one();
        if (duplicated != null) {
            return duplicated;
        }
        ThrowUtils.throwIf(StrUtil.isBlank(lockedPicture.getUrl()), ErrorCode.OPERATION_ERROR, "图片文件不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(lockedPicture.getName()), ErrorCode.OPERATION_ERROR, "图片名称不能为空");
        pictureReviewWorkflowCoordinator.assertSubmissionAllowed(lockedPicture.getId());

        Date now = new Date();
        this.lambdaUpdate()
                .eq(PictureSubmission::getPictureId, lockedPicture.getId())
                .eq(PictureSubmission::getStatus, PictureSubmissionStatusEnum.PENDING.getValue())
                .set(PictureSubmission::getStatus, PictureSubmissionStatusEnum.SUPERSEDED.getValue())
                .set(PictureSubmission::getReviewedAt, now)
                .set(PictureSubmission::getReviewMessage, "已被新的提交版本替代")
                .update();

        PictureSubmission latest = this.lambdaQuery()
                .eq(PictureSubmission::getPictureId, lockedPicture.getId())
                .orderByDesc(PictureSubmission::getVersion)
                .last("LIMIT 1")
                .one();
        int nextVersion = latest == null || latest.getVersion() == null ? 1 : latest.getVersion() + 1;

        PictureSubmission submission = new PictureSubmission();
        submission.setPictureId(lockedPicture.getId());
        submission.setRequestId(requestId);
        submission.setVersion(nextVersion);
        submission.setPictureRevision(defaultRevision(lockedPicture.getRevision()));
        submission.setSnapshotName(lockedPicture.getName());
        submission.setSnapshotUrl(lockedPicture.getUrl());
        submission.setSnapshotIntroduction(lockedPicture.getIntroduction());
        submission.setSnapshotCategory(lockedPicture.getCategory());
        submission.setSnapshotTags(lockedPicture.getTags());
        submission.setSubmittedBy(submitter.getId());
        submission.setSubmittedAt(now);

        String riskLevel = PictureRiskLevelEnum.UNKNOWN.getValue();
        int detectionStatus = PictureDetectionStatusEnum.FAILED.getValue();
        String detectionReason = "AI 安全检测失败，已转人工审核";
        boolean autoPass = false;
        try {
            PictureSafetyResult safetyResult = visionAiApi.detectPictureSafety(lockedPicture.getUrl());
            riskLevel = safetyResult.getRiskLevel();
            detectionStatus = PictureDetectionStatusEnum.SUCCESS.getValue();
            detectionReason = safetyResult.getRiskReason();
            autoPass = PictureRiskLevelEnum.LOW.getValue().equals(riskLevel);
        } catch (Exception e) {
            log.warn("图片安全检测失败，pictureId={}", lockedPicture.getId(), e);
        }

        submission.setRiskLevel(riskLevel);
        submission.setDetectionStatus(detectionStatus);
        submission.setDetectionReason(detectionReason);
        submission.setDetectionAt(now);
        submission.setAutoReviewed(autoPass ? 1 : 0);

        LambdaUpdateWrapper<Picture> pictureUpdate = new LambdaUpdateWrapper<Picture>()
                .eq(Picture::getId, lockedPicture.getId())
                .set(Picture::getIsDraft, 0)
                .set(Picture::getEditTime, now)
                .set(Picture::getRiskLevel, riskLevel)
                .set(Picture::getDetectionStatus, detectionStatus)
                .set(Picture::getDetectionReason, detectionReason)
                .set(Picture::getDetectionAt, now)
                .set(Picture::getAutoReviewed, autoPass ? 1 : 0);
        if (autoPass) {
            submission.setStatus(PictureSubmissionStatusEnum.PASS.getValue());
            submission.setReviewedAt(now);
            submission.setReviewMessage("AI 初审通过：" + StrUtil.blankToDefault(detectionReason, "未发现明显风险"));
            pictureUpdate.set(Picture::getReviewStatus, PictureReviewStatusEnum.PASS.getValue())
                    .set(Picture::getReviewMessage, submission.getReviewMessage())
                    .set(Picture::getReviewerId, null)
                    .set(Picture::getReviewTime, now);
        } else {
            submission.setStatus(PictureSubmissionStatusEnum.PENDING.getValue());
            pictureUpdate.set(Picture::getReviewStatus, PictureReviewStatusEnum.REVIEWING.getValue())
                    .set(Picture::getReviewMessage, detectionReason)
                    .set(Picture::getReviewerId, null)
                    .set(Picture::getReviewTime, null);
        }
        int inserted = pictureMapper.update(null, pictureUpdate);
        ThrowUtils.throwIf(inserted != 1, ErrorCode.OPERATION_ERROR, "图片审核状态更新失败");
        boolean saved = this.save(submission);
        ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR, "提交记录保存失败");
        pictureIndexSyncService.enqueueAfterCommit(lockedPicture.getId(), lockedPicture.getRevision(),
                PictureIndexSyncService.allTargets());
        applicationEventPublisher.publishEvent(new PictureSubmittedEvent(
                lockedPicture.getId(), submission.getId(), submission.getVersion(), submission.getSubmittedBy(),
                submission.getRiskLevel(), autoPass, submission.getSubmittedAt()));
        return submission;
    }

    /**
     * name: 审核提交版本
     * description: 只允许审核仍待处理且修订号与当前图片一致的提交记录
     *
     * @author richdu
     * @date 2026/11/27 15:34
     * @param reviewRequest 审核请求
     * @param reviewer 审核人
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewSubmission(PictureReviewRequest reviewRequest, User reviewer) {
        ThrowUtils.throwIf(reviewRequest == null || reviewRequest.getSubmissionId() == null,
                ErrorCode.PARAMS_ERROR, "提交记录 ID 不能为空");
        Integer reviewStatus = reviewRequest.getReviewStatus();
        ThrowUtils.throwIf(!Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(reviewStatus)
                        && !Integer.valueOf(PictureReviewStatusEnum.REJECT.getValue()).equals(reviewStatus)
                        && !Integer.valueOf(PictureReviewStatusEnum.RETURN.getValue()).equals(reviewStatus),
                ErrorCode.PARAMS_ERROR, "审核状态只能是通过、退回或拒绝");
        String reviewMessage = StrUtil.blankToDefault(reviewRequest.getReviewMessage(), "审核完成");
        ThrowUtils.throwIf(reviewMessage.length() > 512, ErrorCode.PARAMS_ERROR, "审核意见不能超过 512 字");

        // 先无锁读取图片 ID，再按“图片 -> 提交记录”的固定顺序加锁，避免与重新提交事务互相等待
        PictureSubmission submissionPreview = this.getById(reviewRequest.getSubmissionId());
        ThrowUtils.throwIf(submissionPreview == null, ErrorCode.NOT_FOUND_ERROR, "提交记录不存在");
        ThrowUtils.throwIf(reviewRequest.getId() != null && !Objects.equals(reviewRequest.getId(), submissionPreview.getPictureId()),
                ErrorCode.PARAMS_ERROR, "图片与提交记录不匹配");

        Picture picture = lockPicture(submissionPreview.getPictureId());
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        PictureSubmission submission = this.lambdaQuery()
                .eq(PictureSubmission::getId, reviewRequest.getSubmissionId())
                .last("FOR UPDATE")
                .one();
        ThrowUtils.throwIf(submission == null, ErrorCode.NOT_FOUND_ERROR, "提交记录不存在");
        ThrowUtils.throwIf(!Integer.valueOf(PictureSubmissionStatusEnum.PENDING.getValue()).equals(submission.getStatus()),
                ErrorCode.OPERATION_ERROR, "该提交记录已处理，不能重复审核");
        ThrowUtils.throwIf(!Objects.equals(defaultRevision(picture.getRevision()), submission.getPictureRevision()),
                ErrorCode.OPERATION_ERROR, "图片已有新版本，本次审核未生效");
        pictureReviewWorkflowCoordinator.assertReviewTaskAllowed(picture.getId(), reviewRequest.getTaskId());

        Date now = new Date();
        int submissionStatus = PictureReviewStatusEnum.RETURN.getValue() == reviewStatus
                ? PictureSubmissionStatusEnum.RETURN.getValue() : reviewStatus;
        submission.setStatus(submissionStatus);
        submission.setReviewerId(reviewer.getId());
        submission.setReviewedAt(now);
        submission.setReviewMessage(reviewMessage);
        boolean updatedSubmission = this.updateById(submission);
        ThrowUtils.throwIf(!updatedSubmission, ErrorCode.OPERATION_ERROR, "提交记录更新失败");

        LambdaUpdateWrapper<Picture> pictureUpdate = new LambdaUpdateWrapper<Picture>()
                .eq(Picture::getId, picture.getId())
                .eq(Picture::getRevision, submission.getPictureRevision())
                .set(Picture::getIsDraft, PictureReviewStatusEnum.PASS.getValue() == reviewStatus ? 0 : 1)
                .set(Picture::getReviewStatus, reviewStatus)
                .set(Picture::getReviewMessage, reviewMessage)
                .set(Picture::getReviewerId, reviewer.getId())
                .set(Picture::getReviewTime, now);
        int updatedPicture = pictureMapper.update(null, pictureUpdate);
        ThrowUtils.throwIf(updatedPicture != 1, ErrorCode.OPERATION_ERROR, "图片审核状态更新失败");
        pictureIndexSyncService.enqueueAfterCommit(picture.getId(), picture.getRevision(),
                PictureIndexSyncService.allTargets());
        applicationEventPublisher.publishEvent(new PictureReviewedEvent(
                picture.getId(), submission.getId(), submission.getVersion(), reviewer.getId(), reviewStatus,
                reviewMessage, reviewRequest.getTaskId(), now));
    }

    @Override
    public List<PictureSubmissionVO> listByPictureId(Long pictureId) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        List<PictureSubmission> submissionList = this.lambdaQuery()
                .eq(PictureSubmission::getPictureId, pictureId)
                .orderByDesc(PictureSubmission::getVersion)
                .list();
        if (CollUtil.isEmpty(submissionList)) {
            return Collections.emptyList();
        }
        Set<Long> userIds = submissionList.stream()
                .flatMap(item -> java.util.stream.Stream.of(item.getSubmittedBy(), item.getReviewerId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty()
                ? Collections.emptyMap()
                : userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return submissionList.stream().map(item -> toVO(item, userMap)).collect(Collectors.toList());
    }

    private Picture lockPicture(Long pictureId) {
        return pictureMapper.selectOne(new QueryWrapper<Picture>()
                .eq("id", pictureId)
                .last("FOR UPDATE"));
    }

    private PictureSubmissionVO toVO(PictureSubmission submission, Map<Long, User> userMap) {
        PictureSubmissionVO vo = new PictureSubmissionVO();
        BeanUtils.copyProperties(submission, vo);
        User submitter = userMap.get(submission.getSubmittedBy());
        User reviewer = userMap.get(submission.getReviewerId());
        vo.setSubmittedByName(submitter == null ? null : submitter.getUserName());
        vo.setReviewerName(Integer.valueOf(1).equals(submission.getAutoReviewed())
                ? "AI 初审" : reviewer == null ? null : reviewer.getUserName());
        return vo;
    }

    private int defaultRevision(Integer revision) {
        return revision == null ? 0 : revision;
    }
}
