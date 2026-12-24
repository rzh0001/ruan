package com.ruanzh.user.base;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.config.ScopeRuleTestIsolation;
import com.ruanzh.user.config.UserDataPermissionConfig;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.user.provider.UserScopeProvider;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实 INSERT 监听器调度验证：通过 MyBatis-Flex 的 {@link TableInfo#invokeOnInsertListener(Object)}
 * （{@code EntitySqlProvider} 在 insert 前调用的真实入口，含 listener 选择/缓存）验证
 * {@link UserOwnedInsertListener} 被调度并强制覆盖客户端传入的 {@code accountId}。
 */
class UserOwnedInsertListenerDispatchTest {

    private final ScopeRuleTestIsolation scopeRules = new ScopeRuleTestIsolation();

    @BeforeEach
    void setUp() throws Exception {
        // 构造 Config 会向静态规则表注册个人域 STRICT 规则：先记录既有状态，供 @AfterEach 对称清理
        scopeRules.captureExistingAndUnfreeze("exact:" + UserScopeProvider.SYS_API_KEY);
        // 确保 UserOwnedInsertListener 已注册（通过真实 Config 构造器注册，与生产一致）
        new UserDataPermissionConfig();
        // 清 TableInfo 的静态 insertListenerCache：确保 listener 列表在当前注册状态下重新捕获
        Field cacheField = TableInfo.class.getDeclaredField("insertListenerCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<Class<?>, ?> cache = (Map<Class<?>, ?>) cacheField.get(null);
        cache.remove(UserApiKey.class);
    }

    @AfterEach
    void tearDown() {
        scopeRules.cleanup();
        LoginAccountContext.clear();
    }

    private static void loginAs(UUID accountId) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @Test
    void invokeOnInsertListener_registeredListenerForcedOverridesForgedAccountId() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);

        // 客户端伪造的 accountId（另一个账户）：会被强制覆盖为当前登录账户
        UserApiKey entity = new UserApiKey();
        entity.setAccountId(UUID.randomUUID());
        entity.setName("my-key");

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(UserApiKey.class);
        // 真实调度入口：EntitySqlProvider 在 insert 前调用（含 listener 选择/缓存）
        tableInfo.invokeOnInsertListener(entity);

        assertEquals(accountId, entity.getAccountId(), "INSERT 时强制覆盖客户端传入的 accountId 为当前登录账户");
    }

    @Test
    void invokeOnInsertListener_fillsNullAccountIdFromLogin() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);

        UserApiKey entity = new UserApiKey();
        entity.setName("my-key");
        TableInfoFactory.ofEntityClass(UserApiKey.class).invokeOnInsertListener(entity);

        assertEquals(accountId, entity.getAccountId(), "accountId 为 null 时自动回填当前登录账户");
    }

    @Test
    void invokeOnInsertListener_failsClosedWhenNoLoginContext() {
        LoginAccountContext.clear();
        UserApiKey entity = new UserApiKey();
        entity.setName("my-key");

        assertThrows(BusinessException.class,
                () -> TableInfoFactory.ofEntityClass(UserApiKey.class).invokeOnInsertListener(entity),
                "无登录上下文写入个人域必须失败关闭（不写 null account_id）");
        assertEquals(null, entity.getAccountId());
    }

    @Test
    void listener_isRegisteredForUserOwnedEntity_andInvokedThroughRealDispatch() {
        // 确认监听器在 FlexGlobalConfig 的 UserOwnedEntity 监听器列表中（真实注册，不是 mock）
        boolean registered = FlexGlobalConfig.getDefaultConfig()
                .getSupportedInsertListener(UserOwnedEntity.class).stream()
                .anyMatch(l -> l instanceof UserOwnedInsertListener);
        assertTrue(registered, "UserOwnedInsertListener 必须注册到 UserOwnedEntity");
    }

    @Test
    void scopeRuleCleanup_afterConfigConstruction_leavesRegistryReadyForNextRegistration() {
        String pattern = "exact:" + UserScopeProvider.SYS_API_KEY;
        assertNotNull(RuanDataPermissionDialect.findExactRule(pattern),
                "setUp 构造 Config 后个人域规则应存在");

        // 与 @AfterEach 相同的对称注销：按原实例清理后，静态规则表恢复干净
        scopeRules.cleanup();
        assertNull(RuanDataPermissionDialect.findExactRule(pattern), "清理后个人域规则必须移除");
        assertEquals(0, RuanDataPermissionDialect.scopeConditionRuleCount(), "清理后规则表必须为空");

        // 后续测试重新注册同一模式不得再报重复注册（由 @AfterEach 再次清理）
        assertDoesNotThrow(() -> scopeRules.register(
                ScopeRule.strict(pattern, new UserScopeProvider())));
    }
}
