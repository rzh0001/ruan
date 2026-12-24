package com.ruanzh.user.config;

import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeMode;
import com.ruanzh.orm.ScopeNullPolicy;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.provider.UserScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 启动校验：个人域 STRICT 规则（{@code exact:sys_api_key} + REPLACE + DENY）缺失/非 STRICT 时启动必须失败
 * （{@link RuanDataPermissionDialect#assertStrictExactRuleRegistered(String)}），存在 STRICT 规则时通过。
 */
class UserScopeRuleStartupValidationTest {

    private final ScopeRuleTestIsolation scopeRules = new ScopeRuleTestIsolation();

    @BeforeEach
    void setUp() {
        scopeRules.captureExistingAndUnfreeze("exact:" + UserScopeProvider.SYS_API_KEY);
    }

    @AfterEach
    void tearDown() {
        scopeRules.cleanup();
    }

    @Test
    void missingRule_startupValidationFails() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> RuanDataPermissionDialect.assertStrictExactRuleRegistered(
                        "exact:" + UserScopeProvider.SYS_API_KEY));
        assertTrue(ex.getMessage() != null && ex.getMessage().contains("sys_api_key"), ex.getMessage());
    }

    @Test
    void nonStrictRule_startupValidationFails() {
        // 非 STRICT（FALLBACK_GLOBAL 允许超管放行）→ 不合格
        scopeRules.register(ScopeRule.replaceFallback(
                "exact:" + UserScopeProvider.SYS_API_KEY, (table, account) -> null));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> RuanDataPermissionDialect.assertStrictExactRuleRegistered(
                        "exact:" + UserScopeProvider.SYS_API_KEY));
        assertTrue(ex.getMessage() != null && ex.getMessage().contains("STRICT"), ex.getMessage());
    }

    @Test
    void strictRule_startupValidationPasses() {
        String pattern = "exact:" + UserScopeProvider.SYS_API_KEY;
        ScopeRule strictRule = ScopeRule.strict(pattern, new UserScopeProvider());
        scopeRules.register(strictRule);
        assertDoesNotThrow(() -> RuanDataPermissionDialect.assertStrictExactRuleRegistered(pattern));
        // COMBINE + DENY 也不是个人域需要的 STRICT（REPLACE + DENY）
        scopeRules.unregister(strictRule);
        scopeRules.register(new ScopeRule(
                com.ruanzh.orm.ScopeTablePattern.parse(pattern),
                new UserScopeProvider(), ScopeMode.COMBINE, ScopeNullPolicy.DENY));
        assertThrows(IllegalStateException.class,
                () -> RuanDataPermissionDialect.assertStrictExactRuleRegistered(pattern));
    }

    @Test
    void sameNameStrictRuleWithForeignProvider_failsStartupValidation() {
        // 同名 STRICT 规则被其他 provider 占位：方言 STRICT 检查会通过，但个人域 provider 校验必须失败
        scopeRules.register(ScopeRule.strict(
                "exact:" + UserScopeProvider.SYS_API_KEY, (table, account) -> null));
        assertDoesNotThrow(() -> RuanDataPermissionDialect.assertStrictExactRuleRegistered(
                "exact:" + UserScopeProvider.SYS_API_KEY));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                UserDataPermissionConfig::assertUserScopeProviderRegistered,
                "同名 STRICT 非 UserScopeProvider 必须启动校验失败");
        assertTrue(ex.getMessage() != null && ex.getMessage().contains("UserScopeProvider"), ex.getMessage());
    }

    @Test
    void registerUserScopeRuleOnce_foreignSameNameRule_throwsInsteadOfSkip() {
        // 同名 STRICT 规则被其他 provider 占位时，构造配置不能「静默跳过」
        scopeRules.register(ScopeRule.strict(
                "exact:" + UserScopeProvider.SYS_API_KEY, (table, account) -> null));
        assertThrows(IllegalStateException.class, UserDataPermissionConfig::new,
                "同名 STRICT 非 UserScopeProvider 时构造配置必须报错（不能静默跳过）");
    }
}
