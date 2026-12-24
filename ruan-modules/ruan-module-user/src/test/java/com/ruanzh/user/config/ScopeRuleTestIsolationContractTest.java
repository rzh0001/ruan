package com.ruanzh.user.config;

import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.provider.UserScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * {@link ScopeRuleTestIsolation} 契约测试：同一模式的重复捕获幂等，清理后严格恢复既有原实例或干净状态。
 *
 * @author ruanzh
 * @since 1.0
 */
class ScopeRuleTestIsolationContractTest {

    private final ScopeRuleTestIsolation scopeRules = new ScopeRuleTestIsolation();
    private final String pattern = "exact:" + UserScopeProvider.SYS_API_KEY;

    @BeforeEach
    void setUp() {
        scopeRules.captureExistingAndUnfreeze(pattern);
    }

    @AfterEach
    void tearDown() {
        scopeRules.cleanup();
    }

    @Test
    void repeatedCapture_restoresExactExistingRuleInstance() {
        ScopeRuleTestIsolation local = new ScopeRuleTestIsolation();
        ScopeRule existing = ScopeRule.strict(pattern, new UserScopeProvider());
        local.register(existing);

        // 同一模式的等价写法重复捕获：必须幂等，不能生成重复快照导致既有实例被后续快照误删
        local.captureExistingAndUnfreeze(pattern);
        local.captureExistingAndUnfreeze(UserScopeProvider.SYS_API_KEY);
        assertNull(RuanDataPermissionDialect.findExactRule(pattern), "捕获后既有规则应先注销");

        local.register(ScopeRule.strict(pattern, (table, account) -> null));
        local.cleanup();
        assertSame(existing, RuanDataPermissionDialect.findExactRule(pattern),
                "清理后必须恢复测试开始前的既有规则原实例");

        // 还原本测试开始前的干净状态
        RuanDataPermissionDialect.unregisterScopeCondition(existing);
    }

    @Test
    void repeatedCapture_withoutExistingRule_leavesRegistryClean() {
        scopeRules.captureExistingAndUnfreeze(pattern);
        scopeRules.captureExistingAndUnfreeze(pattern);
        scopeRules.register(ScopeRule.strict(pattern, (table, account) -> null));

        scopeRules.cleanup();
        assertNull(RuanDataPermissionDialect.findExactRule(pattern), "原本无规则时清理后必须保持为空");
        assertEquals(0, RuanDataPermissionDialect.scopeConditionRuleCount(), "清理后规则表必须为空");
    }
}
