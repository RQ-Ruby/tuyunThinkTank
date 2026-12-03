package com.rq.tuyunthinktank.manage.auth;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.rq.tuyunthinktank.manage.auth.model.SpaceUserAuthConfig;
import com.rq.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.rq.tuyunthinktank.manage.auth.model.SpaceUserRole;
import com.rq.tuyunthinktank.model.entity.Space;
import com.rq.tuyunthinktank.model.entity.SpaceUser;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.enums.SpaceTypeEnum;
import com.rq.tuyunthinktank.model.enums.SpaceRoleEnum;
import com.rq.tuyunthinktank.service.SpaceUserService;
import com.rq.tuyunthinktank.service.UserService;
import org.springframework.stereotype.Component;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 空间成员权限管理
 */
@Component
public class SpaceUserAuthManager {

    @Resource
    private UserService userService;

    @Resource
    private SpaceUserService spaceUserService;

    public static final SpaceUserAuthConfig SPACE_USER_AUTH_CONFIG;

    static {
        String json = ResourceUtil.readUtf8Str("biz/spaceUserAuthConfig.json");
        SPACE_USER_AUTH_CONFIG = JSONUtil.toBean(json, SpaceUserAuthConfig.class);
    }

    /**
     * 根据角色获取权限列表
     *
     * @param spaceUserRole
     * @return
     */
    public List<String> getPermissionsByRole(String spaceUserRole) {
        if (StrUtil.isBlank(spaceUserRole)) {
            return new ArrayList<>();
        }
        SpaceUserRole role = SPACE_USER_AUTH_CONFIG.getRoles()
                .stream()
                .filter(r -> r.getKey().equals(spaceUserRole))
                .findFirst()
                .orElse(null);
        if (role == null) {
            return new ArrayList<>();
        }
        return role.getPermissions();
    }


    /**
     * 获取权限列表
     *
     * @param space
     * @param loginUser
     * @return
     */
    public List<String> getPermissionList(Space space, User loginUser) {
        if (loginUser == null) {
            return new ArrayList<>();
        }
        // 管理员权限
        List<String> ADMIN_PERMISSIONS = getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue());
        // 系统管理员始终拥有全部空间权限
        if (userService.isAdmin(loginUser)) {
            return ADMIN_PERMISSIONS;
        }
        // 公共图库
        if (space == null) {
            return Collections.singletonList(SpaceUserPermissionConstant.PICTURE_VIEW);
        }
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(space.getSpaceType());
        if (spaceTypeEnum == null) {
            return new ArrayList<>();
        }
        // 空间所有者不依赖成员记录，始终保有全部权限
        if (space.getUserId().equals(loginUser.getId())) {
            return ADMIN_PERMISSIONS;
        }
        // 根据空间获取对应的权限
        switch (spaceTypeEnum) {
            case PRIVATE:
                // 私有空间，仅本人或管理员有所有权限
                return new ArrayList<>();
            case TEAM:
                // 团队空间，查询 SpaceUser 并获取角色和权限
                SpaceUser spaceUser = spaceUserService.lambdaQuery()
                        .eq(SpaceUser::getSpaceId, space.getId())
                        .eq(SpaceUser::getUserId, loginUser.getId())
                        .one();
                if (spaceUser == null) {
                    return new ArrayList<>();
                }
                return getPermissionsByRole(spaceUser.getSpaceRole());
        }
        return new ArrayList<>();
    }

    /**
     * 判断用户是否拥有指定空间权限
     *
     * @param space      空间信息
     * @param loginUser  当前登录用户
     * @param permission 权限码
     * @return 是否拥有权限
     */
    public boolean hasPermission(Space space, User loginUser, String permission) {
        return getPermissionList(space, loginUser).contains(permission);
    }
}
