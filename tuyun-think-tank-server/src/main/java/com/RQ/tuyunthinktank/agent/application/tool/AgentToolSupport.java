package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.RQ.tuyunthinktank.manage.auth.SpaceUserAuthManager;
import com.RQ.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.PictureSubmission;
import com.RQ.tuyunthinktank.model.entity.Space;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.PictureSubmissionService;
import com.RQ.tuyunthinktank.service.SpaceService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 工具实现共享的图片、权限和返回结构逻辑。 */
@Component
public class AgentToolSupport {

    @Resource
    private PictureService pictureService;

    @Resource
    private PicturePermissionService picturePermissionService;

    @Resource
    private PictureSubmissionService pictureSubmissionService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    public AgentActor actor(User user) {
        return AgentActor.builder().user(user).userId(user == null ? null : user.getId())
                .admin(user != null && "admin".equals(user.getUserRole())).build();
    }

    public Picture visiblePicture(Long pictureId, User user) {
        if (pictureId == null) throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片编号不能为空");
        Picture picture = pictureService.getById(pictureId);
        if (picture == null) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        picturePermissionService.assertCanView(picture, user);
        return picture;
    }

    public Picture editablePicture(Long pictureId, User user) {
        Picture picture = visiblePicture(pictureId, user);
        picturePermissionService.assertCanEdit(picture, user);
        return picture;
    }

    public boolean canUpload(Long spaceId, User user) {
        if (spaceId == null) return user != null;
        Space space = spaceService.getById(spaceId);
        return space != null && user != null
                && spaceUserAuthManager.hasPermission(space, user, SpaceUserPermissionConstant.PICTURE_UPLOAD);
    }

    public boolean canManageSpace(Long spaceId, User user) {
        if (spaceId == null) return user != null;
        Space space = spaceService.getById(spaceId);
        return space != null && user != null
                && (space.getUserId().equals(user.getId())
                || "admin".equals(user.getUserRole())
                || spaceUserAuthManager.hasPermission(space, user, SpaceUserPermissionConstant.PICTURE_EDIT));
    }

    public boolean published(Picture picture) {
        return picture != null && !Integer.valueOf(1).equals(picture.getIsDraft())
                && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
    }

    public PictureSubmission latestSubmission(Long pictureId) {
        return pictureSubmissionService.lambdaQuery()
                .eq(PictureSubmission::getPictureId, pictureId)
                .orderByDesc(PictureSubmission::getVersion)
                .last("LIMIT 1").one();
    }

    public Map<String, Object> snapshot(Picture picture) {
        Map<String, Object> value = new LinkedHashMap<>();
        if (picture == null) return value;
        PictureVO vo = PictureVO.objToVo(picture);
        value.put("id", vo.getId());
        value.put("revision", vo.getRevision());
        value.put("name", vo.getName());
        value.put("introduction", vo.getIntroduction());
        value.put("tags", vo.getTags());
        value.put("category", vo.getCategory());
        value.put("url", vo.getUrl());
        value.put("thumbnailUrl", vo.getThumbnailUrl());
        value.put("spaceId", vo.getSpaceId());
        value.put("isDraft", vo.getIsDraft());
        value.put("reviewStatus", vo.getReviewStatus());
        value.put("picWidth", vo.getPicWidth());
        value.put("picHeight", vo.getPicHeight());
        value.put("detailUrl", "/picture/" + vo.getId());
        return value;
    }

    public CandidatePicture candidate(Picture picture, Double score, String reason) {
        return CandidatePicture.builder()
                .pictureId(picture.getId()).revision(picture.getRevision())
                .score(score).reason(reason).picture(snapshot(picture)).build();
    }

    public CandidatePicture candidate(GraphPictureMatchVO match) {
        PictureVO vo = match == null ? null : match.getPicture();
        if (vo == null) return null;
        return CandidatePicture.builder().pictureId(vo.getId()).revision(vo.getRevision())
                .score(null)
                .reason(match.getReason()).picture(vo).build();
    }

    public Double normalizeScore(Double score) {
        if (score == null) return null;
        if (score > 1D) return Math.min(score / 100D, 99.999999D);
        if (score < 0D) return 0D;
        return score;
    }

    public List<Long> longIds(List<String> values) {
        return values == null ? List.of() : values.stream().map(Long::valueOf).toList();
    }

    public boolean sourceReusable(Picture source, User user) {
        if (source == null) return false;
        if (source.getSpaceId() == null) return published(source);
        if (source.getUserId() != null && source.getUserId().equals(user.getId())) return true;
        return canManageSpace(source.getSpaceId(), user);
    }
}