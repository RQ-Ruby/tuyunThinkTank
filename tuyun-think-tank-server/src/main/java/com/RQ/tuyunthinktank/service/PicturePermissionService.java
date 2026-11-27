package com.RQ.tuyunthinktank.service;

import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.manage.auth.SpaceUserAuthManager;
import com.RQ.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.Space;
import com.RQ.tuyunthinktank.model.entity.SpaceUser;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.enums.SpaceTypeEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * description: 集中处理图片查看、编辑和空间访问权限
 *
 * @author richdu
 * @date 2026/11/27 15:20
 */
@Service
public class PicturePermissionService {

    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    /**
     * 判断当前用户能否查看图片
     *
     * @param picture   图片信息
     * @param loginUser 当前登录用户，游客可为空
     * @return 是否可查看
     */
    public boolean canView(Picture picture, User loginUser) {
        if (picture == null) {
            return false;
        }
        if (isSystemAdmin(loginUser)) {
            return true;
        }
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            if (Objects.equals(picture.getUserId(), getUserId(loginUser))) {
                return true;
            }
            return !Integer.valueOf(1).equals(picture.getIsDraft())
                    && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
        }
        Space space = spaceService.getById(spaceId);
        return canViewSpace(space, loginUser);
    }

    /**
     * 校验当前用户能否查看图片，无权限时按图片不存在处理，避免泄露资源
     *
     * @param picture   图片信息
     * @param loginUser 当前登录用户
     */
    public void assertCanView(Picture picture, User loginUser) {
        ThrowUtils.throwIf(!canView(picture, loginUser), ErrorCode.NOT_FOUND_ERROR, "图片不存在");
    }

    /**
     * 判断当前用户能否编辑图片
     *
     * @param picture   图片信息
     * @param loginUser 当前登录用户
     * @return 是否可编辑
     */
    public boolean canEdit(Picture picture, User loginUser) {
        if (picture == null || loginUser == null) {
            return false;
        }
        if (isSystemAdmin(loginUser)) {
            return true;
        }
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            return Objects.equals(picture.getUserId(), loginUser.getId());
        }
        Space space = spaceService.getById(spaceId);
        return spaceUserAuthManager.hasPermission(space, loginUser, SpaceUserPermissionConstant.PICTURE_EDIT);
    }

    /**
     * 校验当前用户能否编辑图片
     *
     * @param picture   图片信息
     * @param loginUser 当前登录用户
     */
    public void assertCanEdit(Picture picture, User loginUser) {
        ThrowUtils.throwIf(!canEdit(picture, loginUser), ErrorCode.NO_AUTH_ERROR, "没有图片编辑权限");
    }

    /**
     * 校验用户能否进入指定空间查看图片
     *
     * @param spaceId   空间 ID
     * @param loginUser 当前登录用户
     */
    public void assertCanViewSpace(Long spaceId, User loginUser) {
        if (spaceId == null) {
            return;
        }
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!spaceUserAuthManager.hasPermission(space, loginUser, SpaceUserPermissionConstant.PICTURE_VIEW),
                ErrorCode.NO_AUTH_ERROR, "没有空间图片查看权限");
    }

    /**
     * 判断用户能否查看空间图片
     *
     * @param space     空间信息
     * @param loginUser 当前登录用户
     * @return 是否可查看
     */
    public boolean canViewSpace(Space space, User loginUser) {
        if (space == null || loginUser == null) {
            return false;
        }
        return spaceUserAuthManager.hasPermission(space, loginUser, SpaceUserPermissionConstant.PICTURE_VIEW);
    }

    /**
     * 批量过滤当前用户不可查看的图片
     *
     * @param pictureList 图片列表
     * @param loginUser   当前登录用户
     * @return 可查看图片列表
     */
    public List<Picture> filterViewable(List<Picture> pictureList, User loginUser) {
        if (pictureList == null || pictureList.isEmpty()) {
            return Collections.emptyList();
        }
        if (isSystemAdmin(loginUser)) {
            return pictureList;
        }
        Set<Long> spaceIds = pictureList.stream()
                .map(Picture::getSpaceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Space> spaceMap = spaceIds.isEmpty()
                ? Collections.emptyMap()
                : spaceService.listByIds(spaceIds).stream()
                .collect(Collectors.toMap(Space::getId, Function.identity()));
        Map<Long, String> memberRoleMap = Collections.emptyMap();
        if (loginUser != null && !spaceIds.isEmpty()) {
            memberRoleMap = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getUserId, loginUser.getId())
                    .in(SpaceUser::getSpaceId, spaceIds)
                    .list()
                    .stream()
                    .collect(Collectors.toMap(SpaceUser::getSpaceId, SpaceUser::getSpaceRole, (left, right) -> left));
        }
        Map<Long, String> finalMemberRoleMap = memberRoleMap;
        return pictureList.stream()
                .filter(picture -> canViewInBatch(picture, loginUser, spaceMap, finalMemberRoleMap))
                .collect(Collectors.toList());
    }

    private boolean canViewInBatch(Picture picture, User loginUser, Map<Long, Space> spaceMap,
                                   Map<Long, String> memberRoleMap) {
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            if (Objects.equals(picture.getUserId(), getUserId(loginUser))) {
                return true;
            }
            return !Integer.valueOf(1).equals(picture.getIsDraft())
                    && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
        }
        if (loginUser == null) {
            return false;
        }
        Space space = spaceMap.get(spaceId);
        if (space == null) {
            return false;
        }
        if (Objects.equals(space.getUserId(), loginUser.getId())) {
            return true;
        }
        if (!Integer.valueOf(SpaceTypeEnum.TEAM.getValue()).equals(space.getSpaceType())) {
            return false;
        }
        String role = memberRoleMap.get(spaceId);
        return spaceUserAuthManager.getPermissionsByRole(role).contains(SpaceUserPermissionConstant.PICTURE_VIEW);
    }

    private boolean isSystemAdmin(User loginUser) {
        return loginUser != null && "admin".equals(loginUser.getUserRole());
    }

    private Long getUserId(User loginUser) {
        return loginUser == null ? null : loginUser.getId();
    }
}
