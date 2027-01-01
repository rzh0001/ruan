package com.ruanzh.auth.web;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * {@link LoginAccountContextInterceptor}：请求入口解析一次登录态并清理 ThreadLocal。
 */
class LoginAccountContextInterceptorTest {

    private final LoginAccountContextInterceptor interceptor = new LoginAccountContextInterceptor();

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    @Test
    void preHandle_resolvesOnce_andAfterCompletionClearsThreadLocal() {
        SaSession session = mock(SaSession.class);
        LoginAccount account = new LoginAccount();
        when(session.getModel(com.ruanzh.constant.Constants.LOGIN_USER_KEY, LoginAccount.class))
                .thenReturn(account);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            assertTrue(interceptor.preHandle(null, null, null));

            // 入口解析成功并写入请求级上下文
            LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
            assertNotNull(snapshot);
            assertTrue(snapshot.loggedIn());
            assertSame(account, snapshot.loginAccount());

            // 请求内多次读取不再调用 StpUtil
            stp.verify(StpUtil::isLogin, org.mockito.Mockito.times(1));
            stp.verify(StpUtil::getSession, org.mockito.Mockito.times(1));
            assertSame(account, LoginAccountContext.get().loginAccount());

            interceptor.afterCompletion(null, null, null, null);
            assertNull(LoginAccountContext.get(), "请求结束必须清理 ThreadLocal，避免线程复用串号");
        }
    }

    @Test
    void preHandle_anonymousBindsAnonymousSnapshot() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(false);

            assertTrue(interceptor.preHandle(null, null, null));

            assertNotNull(LoginAccountContext.get());
            assertFalse(LoginAccountContext.get().loggedIn());
        }
    }

    @Test
    void preHandle_apiKeyIdentityBindsSnapshotWithoutResolvingSession() {
        LoginAccount account = new LoginAccount();
        account.setId(java.util.UUID.randomUUID());
        account.setLoginName("agent");
        ApiKeyIdentity identity = new ApiKeyIdentity(java.util.UUID.randomUUID(), "pk_12345678",
                account.getId(), account, java.util.Set.of("file:upload"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY, identity);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertTrue(interceptor.preHandle(request, null, null));

            LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
            assertNotNull(snapshot);
            assertTrue(snapshot.loggedIn());
            assertTrue(snapshot.apiKey(), "API Key 快照必须标记 apiKey=true");
            assertSame(account, snapshot.loginAccount());
            // 不得调用 resolveAndBind（不读 Sa-Token 会话）
            stp.verifyNoInteractions();
        }
    }

    @Test
    void preHandle_clearsStaleSnapshotWhenResolveFails() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, new LoginAccount()));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenThrow(new IllegalStateException("redis down"));

            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                    () -> interceptor.preHandle(null, null, null));

            assertNull(LoginAccountContext.get(), "解析失败不得残留旧快照");
        }
    }
}
