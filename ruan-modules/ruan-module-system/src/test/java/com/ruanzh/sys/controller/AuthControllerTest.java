package com.ruanzh.sys.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.service.AuthService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.mockito.MockedStatic;

/**
 * AuthController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController - 认证控制器")
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    @DisplayName("login - 应委托 authService.login")
    void testLogin_shouldCallService() {
        LoginByPasswordReq req = new LoginByPasswordReq();
        LoginRes loginRes = new LoginRes();
        when(authService.login(req)).thenReturn(loginRes);

        Result<LoginRes> result = authController.login(req);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(authService).login(req);
    }

    @Test
    @DisplayName("loginByEmail - 应委托 authService.loginByEmail")
    void testLoginByEmail_shouldCallService() {
        LoginByEmailReq req = new LoginByEmailReq();
        LoginRes loginRes = new LoginRes();
        when(authService.loginByEmail(req)).thenReturn(loginRes);

        Result<LoginRes> result = authController.loginByEmail(req);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(authService).loginByEmail(req);
    }

    @Test
    @DisplayName("register - 成功返回 true")
    void testRegister_withSuccess_shouldReturnTrue() {
        RegisterReq req = new RegisterReq();
        when(authService.register(req)).thenReturn(true);

        Result<Boolean> result = authController.register(req);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(authService).register(req);
    }

    @Test
    @DisplayName("register - 失败返回错误")
    void testRegister_withFailure_shouldReturnError() {
        RegisterReq req = new RegisterReq();
        when(authService.register(req)).thenReturn(false);

        Result<Boolean> result = authController.register(req);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
        verify(authService).register(req);
    }

    @Test
    @DisplayName("activate - 应委托 authService.activate")
    void testActivate_shouldCallService() {
        Result<String> result = authController.activate("token123");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals("激活成功", result.getData());
        verify(authService).activate("token123");
    }

    @Test
    @DisplayName("activateByLoginName - 应委托 authService.activateByLoginName")
    void testActivateByLoginName_shouldCallService() {
        Result<String> result = authController.activateByLoginName("testuser");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals("激活成功", result.getData());
        verify(authService).activateByLoginName("testuser");
    }

    @Test
    @DisplayName("logout - 应返回成功")
    void testLogout_shouldReturnSuccess() {
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdDefaultNull).thenReturn(null);

            Result<String> result = authController.logout();

            assertTrue(result.getCode() == 200 || result.getCode() == 0);
            assertEquals("登出成功", result.getData());
            stpUtil.verify(StpUtil::logout);
        }
    }

    @Test
    @DisplayName("checkLogin - 应返回登录状态")
    void testCheckLogin_shouldReturnStatus() {
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::isLogin).thenReturn(true);

            Result<Boolean> result = authController.checkLogin();

            assertTrue(result.getCode() == 200 || result.getCode() == 0);
            assertTrue(result.getData());
        }
    }

    @Test
    @DisplayName("health - 返回健康信息")
    void testHealth_shouldReturnOk() {
        Result<String> result = authController.health();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals("认证服务运行正常", result.getData());
    }
}
