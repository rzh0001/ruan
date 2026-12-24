package com.ruanzh.user.config;

import com.mybatisflex.core.FlexGlobalConfig;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.user.base.UserOwnedEntity;
import com.ruanzh.user.base.UserOwnedInsertListener;
import com.ruanzh.user.provider.UserScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link UserDataPermissionConfig} 注册契约：provider 注册到方言注册表（幂等）、
 * INSERT 回填监听器注册到 FlexGlobalConfig（幂等，且对子类实体生效）。
 */
class UserDataPermissionConfigTest {

    private final ScopeRuleTestIsolation scopeRules = new ScopeRuleTestIsolation();

    @BeforeEach
    void setUp() {
        scopeRules.captureExistingAndUnfreeze("exact:" + UserScopeProvider.SYS_API_KEY);
    }

    @AfterEach
    void cleanup() {
        scopeRules.cleanup();
    }

    @Test
    void config_registersProvider_andInsertListener_idempotently() {
        UserDataPermissionConfig config = new UserDataPermissionConfig();
        assertNotNull(config);
        assertEqualsProviderRegistered();

        // 重复 new（幂等）：不会重复注册规则，也不会重复添加 insert listener
        new UserDataPermissionConfig();
        assertEqualsProviderRegistered();

        var listeners = FlexGlobalConfig.getDefaultConfig().getSupportedInsertListener(UserOwnedEntity.class);
        assertNotNull(listeners);
        long count = listeners.stream().filter(l -> l instanceof UserOwnedInsertListener).count();
        assertTrue(count == 1, "UserOwnedInsertListener 只能注册一次（幂等）: " + listeners);
    }

    private static void assertEqualsProviderRegistered() {
        // 规则注册表是全局静态：scopeConditionRuleCount() 是 public，且幂等注册后恒为 1
        assertEquals(1, RuanDataPermissionDialect.scopeConditionRuleCount(),
                "UserScopeProvider 应注册为唯一规则（幂等：重复 new 不重复注册）");
        assertNotNull(UserDataPermissionConfig.userScopeProvider());
        assertNotNull(UserDataPermissionConfig.insertListener());
        assertNotNull(UserDataPermissionConfig.userScopeRule());
        assertTrue(UserDataPermissionConfig.userScopeProvider() instanceof UserScopeProvider);
    }
}
