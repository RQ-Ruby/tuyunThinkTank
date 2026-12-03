package com.rq.tuyunthinktank.manage.auth;

import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.UserService;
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