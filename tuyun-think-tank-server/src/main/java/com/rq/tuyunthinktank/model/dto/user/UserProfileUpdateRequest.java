package com.rq.tuyunthinktank.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 当前登录用户可自行修改的资料字段。
 *
 * <p>不包含账号、密码或角色，避免用户资料接口成为权限提升入口。</p>
 */
@Data
public class UserProfileUpdateRequest implements Serializable {
    private String userName;
    private String userAvatar;
    private String userProfile;
    private static final long serialVersionUID = 1L;
}
