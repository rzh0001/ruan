package com.ruanzh.util;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

/**
 * SaTokenUtils 快照优先（API Key 请求不建 Sa-Token 会话）+ 写会话方法对 API Key 禁止调用。
 *
 * <p>覆盖 §2「必须改造的读身份入口」：getLoginAccount/getLoginIdAsUuid/getLoginAccountId/
 * hasPermission/hasAnyPermission/hasRole/hasAnyRole/getAccessibleDeptIds/isDeptLeader/getDataScope/
 * getDeptId/canAccessDept 优先读快照，内部 StpUtil.isLogin() 守卫不再误判。</p>
 */
class SaTokenUtilsSnapshotTest {

    private static final UUID USER_ID = UUID.fromString("01900000-0000-7000-8000-000000000001");
    private static final UUID USER_DEPT = UUID.fromString("01900000-0000-7000-8000-000000000002");

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    private static LoginAccount apiKeyAccount() {
        LoginAccount account = new LoginAccount();
        account.setId(USER_ID);
        account.setLoginName("agent");
        account.setNickname("Agent Nick");
        account.setPermissions(Set.of("sys:apikey:manage", "file:my:view"));
        account.setRoles(List.of("agent", "user"));
        account.setManagedDeptIds(List.of(USER_DEPT));
        account.setIsDeptLeader(true);
        account.setDataScope(2);
        account.setDeptId(USER_DEPT);
        return account;
    }

    @Test
    void allReadMethods_preferApiKeySnapshot_withoutTouchingSaToken() {
        LoginAccount account = apiKeyAccount();
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            // 快照存在时，全部读方法不得调用 StpUtil（API Key 不建会话，调用只会得到未登录/异常）
            assertEquals(USER_ID, SaTokenUtils.getLoginIdAsUuid());
            assertEquals(USER_ID, SaTokenUtils.getLoginAccountId());
            assertEquals("agent", SaTokenUtils.getLoginAccount().getLoginName());
            assertTrue(SaTokenUtils.hasPermission("sys:apikey:manage"));
            assertFalse(SaTokenUtils.hasPermission("nope"));
            assertTrue(SaTokenUtils.hasAnyPermission("nope", "file:my:view"));
            assertFalse(SaTokenUtils.hasAnyPermission());
            assertTrue(SaTokenUtils.hasRole("agent"));
            assertFalse(SaTokenUtils.hasRole("admin"));
            assertTrue(SaTokenUtils.hasAnyRole("admin", "user"));
            assertFalse(SaTokenUtils.hasAnyRole());
            assertEquals(List.of(USER_DEPT), SaTokenUtils.getAccessibleDeptIds());
            assertTrue(SaTokenUtils.isDeptLeader());
            assertEquals(2, SaTokenUtils.getDataScope());
            assertEquals(USER_DEPT, SaTokenUtils.getDeptId());
            assertTrue(SaTokenUtils.canAccessDept(USER_DEPT));
            assertFalse(SaTokenUtils.canAccessDept(UUID.randomUUID()));
            assertFalse(SaTokenUtils.canAccessDept(null));

            stp.verifyNoInteractions();
        }
    }

    @Test
    void anonymousWebSnapshot_returnsDeniedDefaults_noSaToken() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertNull(SaTokenUtils.getLoginIdAsUuid());
            assertNull(SaTokenUtils.getLoginAccount());
            assertFalse(SaTokenUtils.hasPermission("x"));
            assertFalse(SaTokenUtils.hasAnyPermission("x"));
            assertFalse(SaTokenUtils.hasRole("x"));
            assertFalse(SaTokenUtils.hasAnyRole("x"));
            assertTrue(SaTokenUtils.getAccessibleDeptIds().isEmpty());
            assertFalse(SaTokenUtils.isDeptLeader());
            assertNull(SaTokenUtils.getDataScope());
            assertNull(SaTokenUtils.getDeptId());
            assertFalse(SaTokenUtils.canAccessDept(USER_DEPT));
            stp.verifyNoInteractions();
        }
    }

    @Test
    void loggedInSnapshot_withoutLoginAccount_failClosed() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, null));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertNull(SaTokenUtils.getLoginAccount());
            assertNull(SaTokenUtils.getLoginIdAsUuid());
            assertFalse(SaTokenUtils.hasPermission("x"));
            assertTrue(SaTokenUtils.getAccessibleDeptIds().isEmpty());
            stp.verifyNoInteractions();
        }
    }

    @Test
    void noSnapshot_fallsBackToStpUtil() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(false);
            assertFalse(SaTokenUtils.hasPermission("x"));
            assertNull(SaTokenUtils.getDataScope());
        }
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginId).thenReturn(USER_ID);
            assertEquals(USER_ID, SaTokenUtils.getLoginIdAsUuid());
        }
    }

    @Test
    void writeSessionMethods_areForbiddenForApiKeySnapshots() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, apiKeyAccount(), true));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            // API Key 请求：updateLoginAccount / clearPermissionCache 一律忽略，不写 Sa-Token 会话
            SaTokenUtils.updateLoginAccount(new LoginAccount());
            SaTokenUtils.clearPermissionCache();
            stp.verifyNoInteractions();
        }
    }

    @Test
    void webSnapshot_writeMethodsStillReachSession() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, apiKeyAccount()));
        SaSession session = mock(SaSession.class);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);
            LoginAccount updated = new LoginAccount();
            SaTokenUtils.updateLoginAccount(updated);
            stp.verify(() -> StpUtil.getSession(), org.mockito.Mockito.times(1));
            org.mockito.Mockito.verify(session).set(com.ruanzh.constant.Constants.LOGIN_USER_KEY, updated);

            SaTokenUtils.clearPermissionCache();
            stp.verify(StpUtil::logout, org.mockito.Mockito.times(1));
        }
    }
}
