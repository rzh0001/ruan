package com.ruanzh.context;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * {@link LoginAccountContext} 的解析语义：未登录 / 已登录有账户 / 已登录无账户（仍是已登录，由方言失败关闭）。
 */
class LoginAccountContextTest {

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    @Test
    void anonymous_isResolvedAsNotLoggedIn() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(false);
            LoginAccountContext.Snapshot snapshot = LoginAccountContext.resolve();
            assertFalse(snapshot.loggedIn());
            assertNull(snapshot.loginAccount());
        }
    }

    @Test
    void loggedIn_readsLoginAccountFromSession() {
        SaSession session = mock(SaSession.class);
        LoginAccount account = new LoginAccount();
        account.setId(java.util.UUID.randomUUID());
        when(session.getModel(com.ruanzh.constant.Constants.LOGIN_USER_KEY, LoginAccount.class))
                .thenReturn(account);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            LoginAccountContext.Snapshot snapshot = LoginAccountContext.resolve();

            assertTrue(snapshot.loggedIn());
            assertSame(account, snapshot.loginAccount());
        }
    }

    @Test
    void loggedInButMissingAccount_keepsLoggedInTrueWithNullAccount() {
        SaSession session = mock(SaSession.class);
        when(session.getModel(com.ruanzh.constant.Constants.LOGIN_USER_KEY, LoginAccount.class))
                .thenReturn(null);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            LoginAccountContext.Snapshot snapshot = LoginAccountContext.resolve();

            assertTrue(snapshot.loggedIn(), "已登录但缺账户不能当作未登录");
            assertNull(snapshot.loginAccount());
        }
    }

    @Test
    void notLoginException_isResolvedAsAnonymous() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenThrow(new NotLoginException("未登录", "", ""));
            LoginAccountContext.Snapshot snapshot = LoginAccountContext.resolve();
            assertFalse(snapshot.loggedIn());
        }
    }

    @Test
    void storageFailure_propagatesInsteadOfDegradingToAnonymous() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenThrow(new IllegalStateException("redis down"));
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    LoginAccountContext::resolve);
            assertTrue(ex.getMessage().contains("failed to check login state"));
        }
    }

    @Test
    void resolveAndBind_thenClear_controlsTheThreadLocal() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(false);
            assertNull(LoginAccountContext.get());
            LoginAccountContext.resolveAndBind();
            assertNotNull(LoginAccountContext.get());
            assertFalse(LoginAccountContext.get().loggedIn());
            LoginAccountContext.clear();
            assertNull(LoginAccountContext.get());
        }
    }
}
