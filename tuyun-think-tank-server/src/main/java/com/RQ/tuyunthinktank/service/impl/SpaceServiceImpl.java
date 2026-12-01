package com.RQ.tuyunthinktank.service.impl;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.mapper.SpaceMapper;
import com.RQ.tuyunthinktank.manage.sharding.DynamicShardingManager;
import com.RQ.tuyunthinktank.model.dto.space.SpaceAddRequest;
import com.RQ.tuyunthinktank.model.dto.space.SpaceQueryRequest;
import com.RQ.tuyunthinktank.model.entity.Space;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.SpaceLevelEnum;
import com.RQ.tuyunthinktank.model.enums.SpaceTypeEnum;
import com.RQ.tuyunthinktank.model.entity.SpaceUser;
import com.RQ.tuyunthinktank.model.vo.SpaceRoleEnum;
import com.RQ.tuyunthinktank.service.SpaceUserService;
import com.RQ.tuyunthinktank.model.vo.SpaceVO;
import com.RQ.tuyunthinktank.service.SpaceService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * @author RQ
 * @description 针对表【space(空间)】的数据库操作Service实现
 * @createDate 2025-08-04 18:17:26
 */
@Slf4j
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceService {

    @Resource
    private UserService userService;
    @Resource
    private TransactionTemplate transactionTemplate;  // 注入Spring的事务模板，用于编程式事务管理[6,7](@ref)
    //@Resource
    private DynamicShardingManager dynamicShardingManager;
    @Resource
    private SpaceUserService spaceUserService;

    @Lazy
    @Resource
    private PictureService pictureService;

    /**
     * @description 添加空间
     * @author RQ
     * @date 2025/8/15 下午7:58
     */
    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        // 将请求参数转换为实体对象
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);  // 使用工具类复制DTO属性到实体类

        // 设置默认值：若请求未提供空间名或级别，使用默认值
        if (StrUtil.isBlank(spaceAddRequest.getSpaceName())) {
            space.setSpaceName("默认空间");  // 默认空间名
        }
        if (spaceAddRequest.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());  // 默认空间级别为"普通"
        }
        if(spaceAddRequest.getSpaceType() == null) {
            space.setSpaceType(0);  // 默认空间类型为"个人空间"
        }

        this.fillSpaceBySpace(space);    // 根据空间级别填充额外数据（如权限配置等）
        this.validSpace(space, true);          // 校验空间数据合法性（如字段格式、唯一性等）

        Long userId = loginUser.getId();
        space.setUserId(userId);  // 设置空间所属用户ID

        // 权限校验：非管理员用户尝试创建非普通空间时抛出异常
        if (SpaceLevelEnum.COMMON.getValue() != space.getSpaceLevel() && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限创建指定级别的空间");
        }

        // 对用户ID加锁，防止并发下重复创建空间（锁对象需唯一）
        String lock = String.valueOf(userId).intern();
        synchronized (lock) {
            // 使用事务模板执行数据库操作（确保原子性）
            Long newSpaceId = transactionTemplate.execute(status -> {
                // 检查用户是否已有同类型空间（私有 / 团队 互不影响，每种类型最多一个）
                boolean exists = this.lambdaQuery()
                        .eq(Space::getUserId, userId)
                        .eq(Space::getSpaceType, space.getSpaceType())
                        .exists();
                if (exists) {
                    SpaceTypeEnum typeEnum = SpaceTypeEnum.getEnumByValue(space.getSpaceType());
                    String typeText = typeEnum == null ? "该类型" : typeEnum.getText();
                    throw new BusinessException(ErrorCode.OPERATION_ERROR,
                            "每个用户仅能创建一个" + typeText + "，您已存在一个" + typeText + "，无法重复创建");
                }

                // 保存空间数据到数据库
                boolean result = this.save(space);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "空间创建失败");

                // 如果是团队空间，创建空间成员记录（创建者为管理员）
                if (SpaceTypeEnum.TEAM.getValue() == space.getSpaceType()) {
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    result = spaceUserService.save(spaceUser);
                    ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建团队成员记录失败");
                }

                return space.getId();  // 返回新空间的ID
            });

            // 处理事务执行结果：若返回null则转为-1（表示失败）
            Long spaceId = Optional.ofNullable(newSpaceId).orElse(-1L);
//            if (spaceId != -1L) {
//                dynamicShardingManager.createSpacePictureTable(space);
//            }
            return spaceId;
        }
    }

    /**
     * 删除空间前先逐张清理空间图片，避免逻辑删除空间后留下图片、对象存储和索引孤儿资源。
     */
    @Override
    public void deleteSpace(Long spaceId, User loginUser) {
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间 ID 非法");
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR, "用户未登录");

        Space oldSpace = this.getById(spaceId);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        if (!userService.isAdmin(loginUser) && !oldSpace.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        int deletedPictureCount = 0;
        try {
            while (true) {
                List<Picture> pictureBatch = pictureService.lambdaQuery()
                        .select(Picture::getId)
                        .eq(Picture::getSpaceId, spaceId)
                        .orderByAsc(Picture::getId)
                        .last("LIMIT 200")
                        .list();
                if (CollUtil.isEmpty(pictureBatch)) {
                    break;
                }
                for (Picture picture : pictureBatch) {
                    pictureService.deletePicture(picture.getId(), loginUser);
                    deletedPictureCount++;
                }
            }
        } catch (RuntimeException e) {
            log.error("空间图片清理中断，空间保留待重试，spaceId={}，已删除图片数={}，操作者={}",
                    spaceId, deletedPictureCount, loginUser.getId(), e);
            throw e;
        }

        // 图片清空后再锁定空间并检查一次，防止并发上传把新图片留在已删除空间下
        transactionTemplate.execute(status -> {
            Space lockedSpace = this.lambdaQuery()
                    .eq(Space::getId, spaceId)
                    .last("FOR UPDATE")
                    .one();
            ThrowUtils.throwIf(lockedSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            boolean hasPicture = pictureService.lambdaQuery()
                    .eq(Picture::getSpaceId, spaceId)
                    .exists();
            ThrowUtils.throwIf(hasPicture, ErrorCode.OPERATION_ERROR, "空间仍有图片，已中止删除，请重试");

            spaceUserService.lambdaUpdate()
                    .eq(SpaceUser::getSpaceId, spaceId)
                    .remove();
            boolean removed = this.removeById(spaceId);
            ThrowUtils.throwIf(!removed, ErrorCode.OPERATION_ERROR, "空间删除失败");
            return true;
        });

        log.info("空间删除成功，spaceId={}，已删除图片数={}，操作者={}",
                spaceId, deletedPictureCount, loginUser.getId());
    }

    /**
     * @description 校验空间
     * @author RQ
     * @date 2025/8/4 下午7:43
     */
    @Override
    public void validSpace(Space space, boolean add) {
        // 1. 基础空值校验
        ThrowUtils.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间信息为空");

        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        SpaceLevelEnum enumByValue = SpaceLevelEnum.getEnumByValue(spaceLevel);
        //新增空间类型校验
        Integer spaceType = space.getSpaceType();

        // 2. 添加时，参数校验
        if (add) {
            ThrowUtils.throwIf(StrUtil.isBlank(spaceName), ErrorCode.PARAMS_ERROR, "空间名称不能为空");
            ThrowUtils.throwIf(enumByValue == null, ErrorCode.PARAMS_ERROR, "空间等级错误");
            ThrowUtils.throwIf(spaceType == null || (spaceType != 0 && spaceType != 1), ErrorCode.PARAMS_ERROR, "空间类型错误");

        }
        // 3.修改数据时，如果要改空间级别
        if (spaceLevel != null && enumByValue == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间级别不存在");
        }
        if (StrUtil.isNotBlank(spaceName) && spaceName.length() > 30) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名称过长");
        }

    }

    /**
     * @description 获取空间VO, 单条数据的封装类
     * @author RQ
     * @date 2025/8/4 下午7:55
     */
    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        // 关联用户信息（通过图片实体的 userId 字段）
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            ThrowUtils.throwIf(user == null, ErrorCode.OPERATION_ERROR, "关联用户不存在");
            spaceVO.setUser(userService.getUserVO(user));
        }

        return spaceVO;

    }

    /**
     * @description 分页对象转为VO
     * @author RQ
     * @date 2025/8/4 下午8:11
     */
    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList = spacePage.getRecords();
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }
        // 对象列表 => 封装对象列表
        List<SpaceVO> spaceVOList = spaceList.stream().map(SpaceVO::objToVo).collect(Collectors.toList());
        // 1. 关联查询用户信息
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        spaceVOList.forEach(spaceVO -> {
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            spaceVO.setUser(userService.getUserVO(user));
        });
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    /**
     * @description 获取查询条件
     * @author RQ
     * @date 2025/8/4 下午8:18
     */
    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        // 排序条件
        String sortField = spaceQueryRequest.getSortField();
        // 排序方向
        String sortOrder = spaceQueryRequest.getSortOrder();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        //  空间类型查询
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceType), "spaceType", spaceType);
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceLevel), "spaceLevel", spaceLevel);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);


        // 添加排序条件（支持升序/降序）
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField),
                "ascend".equals(sortOrder),  // 判断排序方向
                sortField);  // 排序字段
        return queryWrapper;
    }

    /**
     * @description 填充空间信息
     * @author RQ
     * @date 2025/8/4 下午8:32
     */
    @Override
    public void fillSpaceBySpace(Space space) {
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        //判断空间等级是否存在
        if (spaceLevelEnum != null) {
            //设置空间大小和数量
            //默认空间大小和数量为空（管理员未未设置），则默认为等级对应的值
            if (space.getMaxSize() == null) {
                space.setMaxSize(spaceLevelEnum.getMaxSize());
            }
            if (space.getMaxCount() == null) {
                space.setMaxCount(spaceLevelEnum.getMaxCount());
            }
        }

    }


}




