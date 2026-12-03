package com.RQ.tuyunthinktank.manage.auth;

import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.UserService;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;

/** 将未登录状态转换为可空用户，供公开图库接口复用。 */
@Component
public class LoginUserResolver {

    private final UserService userService;

    public LoginUserResolver(UserService userService) {
        this.userService = userService;
    }

    public User resolveOrNull(HttpServletRequest request) {
        try {
            return userService.getLoginUser(request);
        } catch (BusinessException ignored) {
            return null;
        }
    }
}