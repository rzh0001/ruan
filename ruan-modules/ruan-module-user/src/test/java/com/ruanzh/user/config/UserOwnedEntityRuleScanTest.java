package com.ruanzh.user.config;

import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.provider.UserScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 扫描校验：所有 {@code @Table} 的 {@code UserOwnedEntity} 子类（当前 {@code UserApiKey} /
 * {@code sys_api_key}）必须已注册 STRICT exact 规则；缺失 → 启动校验失败（防漏注册导致超管/ALL 绕过）。
 */
class UserOwnedEntityRuleScanTest {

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
    void scanFindsUserOwnedTables_andFailsWhenStrictRuleMissing() {
        // 没有 STRICT 规则时扫描校验必须失败（UserApiKey 需要 exact:sys_api_key 的 STRICT 规则）
        assertThrows(IllegalStateException.class, UserDataPermissionConfig::assertAllUserOwnedTablesHaveStrictRule,
                "缺少 STRICT 规则时启动扫描校验必须失败");

        // 注册 STRICT 规则后通过（扫描到 UserApiKey 的表 sys_api_key 有 STRICT 规则）
        RuanDataPermissionDialect.registerScopeCondition(
                ScopeRule.strict("exact:sys_api_key", new UserScopeProvider()));
        assertDoesNotThrow(UserDataPermissionConfig::assertAllUserOwnedTablesHaveStrictRule,
                "所有 UserOwnedEntity 表有 STRICT 规则时扫描校验通过");
    }
}
