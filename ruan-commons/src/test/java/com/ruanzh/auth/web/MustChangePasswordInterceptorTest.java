package com.ruanzh.auth.web;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.constant.Constants;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 首登强制改密拦截器测试：未改密时只放行改密/查询账户/密码状态/登出。
 *
 * @author ruanzh
 * @since 1.0
 */
class MustChangePasswordInterceptorTest {

    private final MustChangePasswordInterceptor interceptor = new MustChangePasswordInterceptor();

    @Test
    void flaggedSession_blocksOtherApi() {
        SaSession session = flaggedSession();
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> interceptor.preHandle(request("/api/system/account"), null, new Object()));
            assertTrue(ex.getMessage().contains("必须先修改密码"));
        }
    }

    @Test
    void flaggedSession_allowsChangePasswordAndSupportingApis() {
        SaSession session = flaggedSession();
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            for (String path : List.of("/api/auth/change-password", "/api/auth/account-info",
                    "/api/auth/password-expired", "/api/auth/logout",
                    "/api/public/password-policy")) {
                assertTrue(interceptor.preHandle(request(path), null, new Object()), path);
            }
        }
    }

    @Test
    void unflaggedOrAnonymousSession_passesAllApis() {
        SaSession session = mock(SaSession.class);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);
            assertTrue(interceptor.preHandle(request("/api/system/account"), null, new Object()));
        }
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(false);
            assertTrue(interceptor.preHandle(request("/api/system/account"), null, new Object()));
        }
    }

    @Test
    void apiKeyRequest_isSkippedWithoutTouchingSaToken() {
        HttpServletRequest request = request("/api/system/account");
        when(request.getAttribute(com.ruanzh.auth.apikey.ApiKeyAuth.ATTR_API_KEY_IDENTITY))
                .thenReturn(new Object());
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertTrue(interceptor.preHandle(request, null, new Object()));
            stp.verifyNoInteractions();
        }
    }

    private static SaSession flaggedSession() {
        SaSession session = mock(SaSession.class);
        when(session.get(Constants.MUST_CHANGE_PASSWORD_KEY)).thenReturn(Boolean.TRUE);
        return session;
    }

    private static HttpServletRequest request(String path) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(path);
        return request;
    }
}
