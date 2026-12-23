package com.ruanzh.base;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/** BaseController.isLogin 快照优先（API Key 可达端点可能调用，不读 Sa-Token 会话）。 */
class BaseControllerLoginSnapshotTest {

    private static class ProbeController extends BaseController {
        boolean login() {
            return isLogin();
        }
    }

    private final ProbeController controller = new ProbeController();

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    @Test
    void apiKeySnapshot_loggedIn_withoutSaTokenSession() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, new com.ruanzh.common.LoginAccount(), true));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertTrue(controller.login(), "快照已 bind 时 isLogin 必须为 true（不读 Sa-Token）");
            stp.verifyNoInteractions();
        }
    }

    @Test
    void anonymousSnapshot_returnsFalse_webSnapshot_true() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertFalse(controller.login());
            stp.verifyNoInteractions();
        }
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, new com.ruanzh.common.LoginAccount()));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertTrue(controller.login());
            stp.verifyNoInteractions();
        }
    }

    @Test
    void noSnapshot_fallsBackToStpUtil() {
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            assertTrue(controller.login());
        }
        com.ruanzh.context.LoginAccountContext.clear();
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(false);
            assertFalse(controller.login());
        }
    }

    @Test
    void getCurrentUserId_usesSnapshot() {
        UUID id = UUID.randomUUID();
        com.ruanzh.common.LoginAccount account = new com.ruanzh.common.LoginAccount();
        account.setId(id);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertEquals(id, controller.getCurrentUserId());
            stp.verifyNoInteractions();
        }
    }
}
