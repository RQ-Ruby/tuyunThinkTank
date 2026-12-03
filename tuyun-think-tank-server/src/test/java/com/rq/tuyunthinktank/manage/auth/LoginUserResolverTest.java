package com.rq.tuyunthinktank.manage.auth;

import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoginUserResolverTest {

    @Test
    void resolvesLoggedInUser() {
        UserService userService = mock(UserService.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        User user = new User();
        when(userService.getLoginUser(request)).thenReturn(user);
        LoginUserResolver resolver = new LoginUserResolver(userService);

        assertSame(user, resolver.resolveOrNull(request));
    }

    @Test
    void missingLoginBecomesNull() {
        UserService userService = mock(UserService.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        when(userService.getLoginUser(request)).thenThrow(new BusinessException(ErrorCode.NOT_LOGIN_ERROR));
        LoginUserResolver resolver = new LoginUserResolver(userService);

        assertNull(resolver.resolveOrNull(request));
    }

    @Test
    void otherFailuresStillPropagate() {
        UserService userService = mock(UserService.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        when(userService.getLoginUser(request)).thenThrow(new IllegalStateException("database down"));
        LoginUserResolver resolver = new LoginUserResolver(userService);

        assertThrows(IllegalStateException.class, () -> resolver.resolveOrNull(request));
    }
}