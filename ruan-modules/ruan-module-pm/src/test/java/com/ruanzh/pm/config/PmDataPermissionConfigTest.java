package com.ruanzh.pm.config;

import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeMode;
import com.ruanzh.orm.ScopeNullPolicy;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.orm.ScopeTablePattern;
import com.ruanzh.pm.permission.PmProjectScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link PmDataPermissionConfig} 注册契约：
 * <ul>
 *     <li>{@code prefix:pm_*} 规则以 REPLACE + FALLBACK_GLOBAL 注册，provider 为 {@link PmProjectScopeProvider}；</li>
 *     <li>幂等：重复构造不再重复注册；同一 JVM 二次 Spring 上下文可启动（冻结后重新注册不报错）；</li>
 *     <li>启动断言：规则存在且 provider 归属正确，否则 fail-fast；</li>
 *     <li>与其它模块规则（user_* / exact:sys_api_key）不重叠，{@code freezeScopeConditionRules()} 通过。</li>
 * </ul>
 */
class PmDataPermissionConfigTest {

    @AfterEach
    void tearDown() {
        ScopeRule existing = RuanDataPermissionDialect.findScopeRule(PmDataPermissionConfig.PM_TABLE_PATTERN);
        if (existing != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(existing);
        }
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
    }

    @Test
    void rule_isPrefixPm_replaceFallback_withPmProjectScopeProvider() {
        assertEquals(ScopeTablePattern.Kind.PREFIX, PmDataPermissionConfig.PM_SCOPE_RULE.pattern().kind(),
                "pm_* 是 prefix 规则");
        assertEquals("pm_", PmDataPermissionConfig.PM_SCOPE_RULE.pattern().text());
        assertEquals(ScopeMode.REPLACE, PmDataPermissionConfig.PM_SCOPE_RULE.mode(),
                "项目域规则 REPLACE（provider 条件接管，不叠加 legacy）");
        assertEquals(ScopeNullPolicy.FALLBACK_GLOBAL, PmDataPermissionConfig.PM_SCOPE_RULE.nullPolicy(),
                "项目域规则 FALLBACK_GLOBAL（超管例外由 provider 返回非空 1=1 实现，绝不以 null 放行）");
        assertTrue(PmDataPermissionConfig.PM_SCOPE_RULE.provider() instanceof PmProjectScopeProvider);
    }

    @Test
    void config_registersRootRule_idempotently() {
        RuanDataPermissionDialect.unregisterScopeCondition(PmDataPermissionConfig.pmScopeRule());
        new PmDataPermissionConfig();
        ScopeRule registered = RuanDataPermissionDialect.findScopeRule(PmDataPermissionConfig.PM_TABLE_PATTERN);
        assertNotNull(registered, "构造后必须已注册 prefix:pm_* 规则");
        assertTrue(registered.provider() instanceof PmProjectScopeProvider);
        assertEquals(ScopeMode.REPLACE, registered.mode());
        assertEquals(ScopeNullPolicy.FALLBACK_GLOBAL, registered.nullPolicy());

        // 重复 new（幂等）：不再重复注册、不抛错
        assertDoesNotThrow(() -> new PmDataPermissionConfig());
        assertEquals(registered, RuanDataPermissionDialect.findScopeRule(PmDataPermissionConfig.PM_TABLE_PATTERN));
    }

    @Test
    void startupAssertion_passesWhenRegistered_failsWhenMissing() {
        RuanDataPermissionDialect.unregisterScopeCondition(PmDataPermissionConfig.pmScopeRule());
        assertThrows(IllegalStateException.class, PmDataPermissionConfig::assertPmScopeRuleRegistered,
                "未注册 pm_* 规则 → 启动断言失败（fail-fast）");
        new PmDataPermissionConfig();
        assertDoesNotThrow(PmDataPermissionConfig::assertPmScopeRuleRegistered);
    }

    @Test
    void startupAssertion_failsWhenRuleProviderIsForeign() {
        ScopeRule existing = RuanDataPermissionDialect.findScopeRule(PmDataPermissionConfig.PM_TABLE_PATTERN);
        if (existing != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(existing);
        }
        ScopeRule foreign = ScopeRule.replaceFallback(PmDataPermissionConfig.PM_TABLE_PATTERN, (t, a) -> null);
        RuanDataPermissionDialect.registerScopeCondition(foreign);
        try {
            assertThrows(IllegalStateException.class, PmDataPermissionConfig::assertPmScopeRuleRegistered,
                    "pm_* 规则被其它 provider 占位 → 启动断言失败");
        } finally {
            RuanDataPermissionDialect.unregisterScopeCondition(foreign);
        }
    }

    @Test
    void pmPrefixDoesNotOverlapWithUserScopeRules_freezesCleanly() {
        // 其它模块规则：user_* 前缀与 exact:sys_api_key（个人域）
        ScopeRule userPrefix = ScopeRule.replaceFallback("prefix:user_*", (t, a) -> null);
        ScopeRule userExact = ScopeRule.strict("exact:sys_api_key", (t, a) -> null);
        RuanDataPermissionDialect.registerScopeCondition(userPrefix);
        RuanDataPermissionDialect.registerScopeCondition(userExact);
        try {
            new PmDataPermissionConfig();
            assertDoesNotThrow(RuanDataPermissionDialect::freezeScopeConditionRules,
                    "pm_* 与 user_* / exact:sys_api_key 不重叠，freeze 冲突检测必须通过");
            // 冻结后运行期注册被拒绝
            assertThrows(IllegalStateException.class, () -> RuanDataPermissionDialect.registerScopeCondition(
                    ScopeRule.replaceFallback("prefix:later_*", (t, a) -> null)));
        } finally {
            RuanDataPermissionDialect.unfreezeScopeConditionRulesForTest();
            RuanDataPermissionDialect.unregisterScopeCondition(userPrefix);
            RuanDataPermissionDialect.unregisterScopeCondition(userExact);
        }
    }

    @Test
    void springContext_registersRule_freezesRegistry_assertionBeanPresent() {
        RuanDataPermissionDialect.unregisterScopeCondition(PmDataPermissionConfig.pmScopeRule());
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(com.ruanzh.orm.ScopeConditionRegistryConfiguration.class, PmDataPermissionConfig.class);
            context.refresh();
            ScopeRule rule = RuanDataPermissionDialect.findScopeRule(PmDataPermissionConfig.PM_TABLE_PATTERN);
            assertNotNull(rule, "Spring 上下文启动后 prefix:pm_* 规则必须已注册");
            assertTrue(rule.provider() instanceof PmProjectScopeProvider);
            // 冻结后运行期注册被拒
            assertThrows(IllegalStateException.class, () -> RuanDataPermissionDialect.registerScopeCondition(
                    ScopeRule.replaceFallback("prefix:frozen_probe_*", (t, a) -> null)));
        }
        // 上下文关闭后解锁：同 JVM 二次上下文可再次启动（幂等）
        try (AnnotationConfigApplicationContext second = new AnnotationConfigApplicationContext()) {
            second.register(com.ruanzh.orm.ScopeConditionRegistryConfiguration.class, PmDataPermissionConfig.class);
            second.refresh();
            assertNotNull(RuanDataPermissionDialect.findScopeRule(PmDataPermissionConfig.PM_TABLE_PATTERN));
        }
    }
}
