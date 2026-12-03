package com.rq.tuyunthinktank.controller;
import com.rq.tuyunthinktank.annotation.AuthCheck;
import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.DeleteRequest;
import com.rq.tuyunthinktank.common.ResultUtils;
import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.constant.UserConstant;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.exception.ThrowUtils;
import com.rq.tuyunthinktank.manage.auth.SpaceUserAuthManager;
import com.rq.tuyunthinktank.model.dto.space.*;
import com.rq.tuyunthinktank.model.entity.Space;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.enums.SpaceLevelEnum;
import com.rq.tuyunthinktank.model.enums.UserRoleEnum;
import com.rq.tuyunthinktank.model.vo.SpaceLevelVO;
import com.rq.tuyunthinktank.model.vo.SpaceVO;
import com.rq.tuyunthinktank.service.SpaceService;
import com.rq.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 空间管理
 */
@RestController
@Slf4j
@RequestMapping("/space")
public class SpaceController {
    @Resource
    private SpaceService spaceService;
    @Resource
    private UserService userService;
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @Resource
    private TuyunProperties tuyunProperties;





/**
 * 获取空间级别列表
 */
    @GetMapping("/list/level")
    public BaseResponse<List<SpaceLevelVO>> listSpaceLevel() {
        // 将枚举值流式处理为SpaceLevelVO对象列表
        List<SpaceLevelVO> spaceLevelList = Arrays.stream(SpaceLevelEnum.values())
                .map(spaceLevelEnum ->
                        // 构造空间级别传输对象
                        new SpaceLevelVO(
                                spaceLevelEnum.getValue(),     // 级别标识值
                                spaceLevelEnum.getText(),      // 级别描述文本
                                spaceLevelEnum.getMaxCount(),  // 允许的最大文件数
                                spaceLevelEnum.getMaxSize()    // 允许的最大存储空间(单位：字节)
                        )
                )
                .collect(Collectors.toList());

        // 包装为成功响应
        return ResultUtils.success(spaceLevelList);
    }

    /**
     * 添加空间
     */
    @PostMapping("/add")
    public BaseResponse<Long> addSpace(@RequestBody SpaceAddRequest spaceAddRequest, HttpServletRequest request) {
        // 校验请求参数是否为空
        ThrowUtils.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR);
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        // 调用服务层添加空间
        long newId = spaceService.addSpace(spaceAddRequest, loginUser);
        return ResultUtils.success(newId);
    }

    /**
     * 空间删除
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteSpace(@RequestBody DeleteRequest deleteRequest,
                                             HttpServletRequest request) {
        // 1. 参数校验（使用ThrowUtils统一校验逻辑）
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 2. 获取登录用户（带登录态校验）
        User loginUser = userService.getLoginUser(request);
        // 3. 服务层负责图片级联清理、成员清理、权限校验和空间删除
        spaceService.deleteSpace(deleteRequest.getId(), loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 更新空间（仅管理员可用）
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateSpace(@RequestBody SpaceUpdateRequest spaceUpdateRequest,
                                               HttpServletRequest request) {
        // 1. 基础参数校验
        ThrowUtils.throwIf(spaceUpdateRequest == null || spaceUpdateRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 2. 获取登录用户（带权限校验）
        User loginUser = userService.getLoginUser(request);
        // 3. 转换DTO到实体
        Space space = new Space();
        BeanUtils.copyProperties(spaceUpdateRequest, space);
        // 填充创建信息
        spaceService.fillSpaceBySpace(space);
        // 4. 业务校验（包含权限校验）
        Space oldSpace = spaceService.getById(space.getId());

        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");

        spaceService.validSpace(space,false);

        // 6. 执行更新操作
        boolean result = spaceService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "空间更新失败");

        log.info("空间更新成功 ID:{} 操作者:{}", space.getId(), loginUser.getId());
        return ResultUtils.success(true);
    }

    /**
     * 根据 id 获取空间（仅管理员可用）
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Space> getSpaceById(long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 查询数据库
        Space space = spaceService.getById(id);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        // 获取封装类
        return ResultUtils.success(space);
    }

    /**
     * 根据 id 获取空间（封装类）
     */
    @GetMapping("/get/vo")
    public BaseResponse<SpaceVO> getSpaceVOById(long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 查询数据库
        Space space = spaceService.getById(id);
        ThrowUtils.throwIf(space== null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        SpaceVO spaceVO = spaceService.getSpaceVO(space, request);
        User loginUser = userService.getLoginUser(request);
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        spaceVO.setPermissionList(permissionList);
        // 获取封装类
        return ResultUtils.success(spaceVO);
    }

    /**
     * 分页获取空间列表（仅管理员可用）
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<Space>> listSpaceByPage(@RequestBody SpaceQueryRequest spaceQueryRequest) {
        long current = spaceQueryRequest.getCurrent();
        long size = spaceQueryRequest.getPageSize();
        //执行分页查询
        Page<Space> spacePage = spaceService.page(new Page<>(current, size),
                //spaceService.getQueryWrapper()构建MyBatis-Plus查询条件
                spaceService.getQueryWrapper(spaceQueryRequest));
        return ResultUtils.success(spacePage);
    }

    /**
     * 分页获取空间列表（封装类）
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<SpaceVO>> listSpaceVOByPage(@RequestBody SpaceQueryRequest spaceQueryRequest,
                                                         HttpServletRequest request) { // 移除 request 参数
        // 参数校验（增强健壮性）
        ThrowUtils.throwIf(spaceQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        long current = spaceQueryRequest.getCurrent();
        long size = spaceQueryRequest.getPageSize();
        ThrowUtils.throwIf(current <= 0 || size <= 0, ErrorCode.PARAMS_ERROR, "分页参数错误");
        ThrowUtils.throwIf(size > tuyunProperties.getBatch().getMaxPageSize(), ErrorCode.PARAMS_ERROR, "单页数量超过配置限制");

        // 查询数据库
        Page<Space> spacePage = spaceService.page(new Page<>(current, size),
                spaceService.getQueryWrapper(spaceQueryRequest));
        // 获取脱敏数据（包含关联用户信息）
        Page<SpaceVO> voPage = spaceService.getSpaceVOPage(spacePage,request);

        // 修改日志记录方式（移除登录用户依赖）
        log.info("空间分页查询成功 当前页:{}", current);
        return ResultUtils.success(voPage);
    }

    /**
     * 编辑空间(创建者或管理员)
     */
    @PostMapping("/edit")
    public BaseResponse<Boolean> editSpace(@RequestBody SpaceEditRequest spaceEditRequest,
                                             HttpServletRequest request) {
        // 1. 基础参数校验
        ThrowUtils.throwIf(spaceEditRequest == null || spaceEditRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 2. 转换 DTO 到实体
        Space space = new Space();
        BeanUtils.copyProperties(spaceEditRequest, space);
        // 更新编辑时间
        space.setEditTime(new Date());
        // 3. 业务规则校验
        User loginUser = userService.getLoginUser(request);
        Space oldSpace = spaceService.getById(space.getId());
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        // 权限校验：仅允许编辑自己的空间或管理员
        ThrowUtils.throwIf(!oldSpace.getUserId().equals(loginUser.getId()) &&
                        !UserRoleEnum.ADMIN.getValue().equals(loginUser.getUserRole()),
                ErrorCode.NO_AUTH_ERROR);
        // 只有空间级别真正变化时才重算额度；普通改名不能覆盖管理员自定义容量
        if (spaceEditRequest.getSpaceLevel() != null
                && !spaceEditRequest.getSpaceLevel().equals(oldSpace.getSpaceLevel())) {
            ThrowUtils.throwIf(!userService.isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR, "只有管理员可以调整空间容量级别");
            spaceService.fillSpaceBySpace(space);
        }
        spaceService.validSpace(space,false);
        // 5. 操作数据库
        boolean result = spaceService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "空间更新失败");

        log.info("空间编辑成功 ID:{} 操作者:{}", space.getId(), loginUser.getId());
        return ResultUtils.success(true);
    }








}
