package com.rq.tuyunthinktank.controller;

import cn.hutool.core.util.ObjectUtil;
import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.DeleteRequest;
import com.rq.tuyunthinktank.common.ResultUtils;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.exception.ThrowUtils;
import com.rq.tuyunthinktank.manage.auth.annotation.SaSpaceCheckPermission;
import com.rq.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.rq.tuyunthinktank.model.dto.spaceuser.SpaceUserAddRequest;
import com.rq.tuyunthinktank.model.dto.spaceuser.SpaceUserEditRequest;
import com.rq.tuyunthinktank.model.dto.spaceuser.SpaceUserQueryRequest;
import com.rq.tuyunthinktank.model.entity.Space;
import com.rq.tuyunthinktank.model.entity.SpaceUser;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.enums.SpaceRoleEnum;
import com.rq.tuyunthinktank.model.vo.SpaceUserVO;
import com.rq.tuyunthinktank.service.SpaceService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.SpaceUserService;
import com.rq.tuyunthinktank.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 空间成员管理
 */
@RestController
@RequestMapping("/spaceUser")
@Slf4j
public class SpaceUserController {

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private UserService userService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private PictureService pictureService;

    /**
     * 添加成员到空间
     */
    @PostMapping("/add")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<Long> addSpaceUser(@RequestBody SpaceUserAddRequest spaceUserAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserAddRequest == null, ErrorCode.PARAMS_ERROR);
        long id = spaceUserService.addSpaceUser(spaceUserAddRequest);
        pictureService.invalidatePictureListCache();
        return ResultUtils.success(id);
    }

    /**
     * 从空间移除成员
     */
    @PostMapping("/delete")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<Boolean> deleteSpaceUser(@RequestBody DeleteRequest deleteRequest,
                                                 HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long id = deleteRequest.getId();
        // 判断是否存在
        SpaceUser oldSpaceUser = spaceUserService.getById(id);
        ThrowUtils.throwIf(oldSpaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        protectSpaceOwnerAndAdmin(oldSpaceUser, null);
        // 操作数据库
        boolean result = spaceUserService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        pictureService.invalidatePictureListCache();
        return ResultUtils.success(true);
    }

    /**
     * 查询某个成员在某个空间的信息
     */
    @PostMapping("/get")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<SpaceUser> getSpaceUser(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest) {
        // 参数校验
        ThrowUtils.throwIf(spaceUserQueryRequest == null, ErrorCode.PARAMS_ERROR);
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        Long userId = spaceUserQueryRequest.getUserId();
        ThrowUtils.throwIf(ObjectUtil.hasEmpty(spaceId, userId), ErrorCode.PARAMS_ERROR);
        // 查询数据库
        SpaceUser spaceUser = spaceUserService.getOne(spaceUserService.getQueryWrapper(spaceUserQueryRequest));
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(spaceUser);
    }

    /**
     * 查询成员信息列表
     */
    @PostMapping("/list")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<List<SpaceUserVO>> listSpaceUser(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest,
                                                         HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserQueryRequest == null, ErrorCode.PARAMS_ERROR);
        List<SpaceUser> spaceUserList = spaceUserService.list(
                spaceUserService.getQueryWrapper(spaceUserQueryRequest)
        );
        return ResultUtils.success(spaceUserService.getSpaceUserVOList(spaceUserList));
    }

    /**
     * 编辑成员信息（设置权限）
     */
    @PostMapping("/edit")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<Boolean> editSpaceUser(@RequestBody SpaceUserEditRequest spaceUserEditRequest,
                                               HttpServletRequest request) {
        if (spaceUserEditRequest == null || spaceUserEditRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 将实体类和 DTO 进行转换
        SpaceUser spaceUser = new SpaceUser();
        BeanUtils.copyProperties(spaceUserEditRequest, spaceUser);
        // 数据校验
        spaceUserService.validSpaceUser(spaceUser, false);
        // 判断是否存在
        long id = spaceUserEditRequest.getId();
        SpaceUser oldSpaceUser = spaceUserService.getById(id);
        ThrowUtils.throwIf(oldSpaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        protectSpaceOwnerAndAdmin(oldSpaceUser, spaceUser.getSpaceRole());
        // 操作数据库
        boolean result = spaceUserService.updateById(spaceUser);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        pictureService.invalidatePictureListCache();
        return ResultUtils.success(true);
    }

    /**
     * 查询我加入的团队空间列表
     */
    @PostMapping("/list/my")
    public BaseResponse<List<SpaceUserVO>> listMyTeamSpace(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        SpaceUserQueryRequest spaceUserQueryRequest = new SpaceUserQueryRequest();
        spaceUserQueryRequest.setUserId(loginUser.getId());
        List<SpaceUser> spaceUserList = spaceUserService.list(
                spaceUserService.getQueryWrapper(spaceUserQueryRequest)
        );
        List<SpaceUserVO> voList = spaceUserService.getSpaceUserVOList(spaceUserList);
        // 过滤掉空间已删除的孤立成员记录（防止前端显示无名团队）
        voList = voList.stream()
                .filter(vo -> vo.getSpace() != null && vo.getSpace().getId() != null)
                .collect(java.util.stream.Collectors.toList());
        return ResultUtils.success(voList);
    }

    private void protectSpaceOwnerAndAdmin(SpaceUser oldSpaceUser, String newRole) {
        Space space = spaceService.getById(oldSpaceUser.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        boolean isOwner = oldSpaceUser.getUserId().equals(space.getUserId());
        ThrowUtils.throwIf(isOwner && newRole == null, ErrorCode.OPERATION_ERROR, "空间所有者不能退出团队");
        ThrowUtils.throwIf(isOwner && !SpaceRoleEnum.ADMIN.getValue().equals(newRole),
                ErrorCode.OPERATION_ERROR, "空间所有者必须保留管理员角色");
        boolean isAdmin = SpaceRoleEnum.ADMIN.getValue().equals(oldSpaceUser.getSpaceRole());
        boolean demoteAdmin = newRole != null && !SpaceRoleEnum.ADMIN.getValue().equals(newRole);
        if (isAdmin && (newRole == null || demoteAdmin)) {
            long adminCount = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, oldSpaceUser.getSpaceId())
                    .eq(SpaceUser::getSpaceRole, SpaceRoleEnum.ADMIN.getValue())
                    .count();
            ThrowUtils.throwIf(adminCount <= 1, ErrorCode.OPERATION_ERROR, "团队至少需要保留一名管理员");
        }
    }
}
