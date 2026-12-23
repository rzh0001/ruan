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

    private ScopeRule existing;

    @BeforeEach
    void setUp() {
        existing = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
        if (existing != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(existing);
        }
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
    }

    @AfterEach
    void tearDown() {
        ScopeRule any = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
        if (any != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(any);
        }
        if (existing != null) {
            RuanDataPermissionDialect.registerScopeCondition(existing);
        }
    }

    @Test
    void missingRule_startupValidationFails() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:sys_api_key"));
        assertTrue(ex.getMessage() != null && ex.getMessage().contains("sys_api_key"), ex.getMessage());
    }

    @Test
    void nonStrictRule_startupValidationFails() {
        // 非 STRICT（FALLBACK_GLOBAL 允许超管放行）→ 不合格
        RuanDataPermissionDialect.registerScopeCondition(ScopeRule.replaceFallback(
                "exact:sys_api_key", (table, account) -> null));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:sys_api_key"));
        assertTrue(ex.getMessage() != null && ex.getMessage().contains("STRICT"), ex.getMessage());
    }

    @Test
    void strictRule_startupValidationPasses() {
        RuanDataPermissionDialect.registerScopeCondition(ScopeRule.strict(
                "exact:sys_api_key", new UserScopeProvider()));
        assertDoesNotThrow(() -> RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:sys_api_key"));
        // COMBINE + DENY 也不是个人域需要的 STRICT（REPLACE + DENY）
        RuanDataPermissionDialect.unregisterScopeCondition(
                RuanDataPermissionDialect.findExactRule("exact:sys_api_key"));
        RuanDataPermissionDialect.registerScopeCondition(new ScopeRule(
                com.ruanzh.orm.ScopeTablePattern.parse("exact:sys_api_key"),
                new UserScopeProvider(), ScopeMode.COMBINE, ScopeNullPolicy.DENY));
        assertThrows(IllegalStateException.class,
                () -> RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:sys_api_key"));
    }

    @Test
    void sameNameStrictRuleWithForeignProvider_failsStartupValidation() {
        // 同名 STRICT 规则被其他 provider 占位：方言 STRICT 检查会通过，但个人域 provider 校验必须失败
        RuanDataPermissionDialect.registerScopeCondition(
                ScopeRule.strict("exact:sys_api_key", (table, account) -> null));
        assertDoesNotThrow(() -> RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:sys_api_key"));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                UserDataPermissionConfig::assertUserScopeProviderRegistered,
                "同名 STRICT 非 UserScopeProvider 必须启动校验失败");
        assertTrue(ex.getMessage() != null && ex.getMessage().contains("UserScopeProvider"), ex.getMessage());
    }

    @Test
    void registerUserScopeRuleOnce_foreignSameNameRule_throwsInsteadOfSkip() {
        // 同名 STRICT 规则被其他 provider 占位时，构造配置不能「静默跳过」
        RuanDataPermissionDialect.registerScopeCondition(
                ScopeRule.strict("exact:sys_api_key", (table, account) -> null));
        assertThrows(IllegalStateException.class, UserDataPermissionConfig::new,
                "同名 STRICT 非 UserScopeProvider 时构造配置必须报错（不能静默跳过）");
    }
}
