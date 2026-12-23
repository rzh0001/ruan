package com.ruanzh.user.config;

import com.mybatisflex.core.FlexGlobalConfig;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeConditionRegistryConfiguration;
import com.ruanzh.orm.ScopeNullPolicy;
import com.ruanzh.orm.ScopeMode;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.base.UserOwnedEntity;
import com.ruanzh.user.base.UserOwnedInsertListener;
import com.ruanzh.user.provider.UserScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实 Spring 上下文启动回归：{@link UserDataPermissionConfig} 被扫描、{@code exact:sys_api_key}
 * STRICT 规则已注册、规则表在启动完成后冻结、{@link UserOwnedInsertListener} 注册到
 * {@link UserOwnedEntity}；上下文关闭后注册表解锁（同 JVM 二次上下文可再启动）。
 */
class UserDataPermissionSpringContextTest {

    @BeforeEach
    void setUp() {
        // 起点干净：注销可能残留的个人域规则并解锁
        ScopeRule existing = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
        if (existing != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(existing);
        }
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
    }

    @AfterEach
    void tearDown() {
        ScopeRule existing = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
        if (existing != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(existing);
        }
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
    }

    @Test
    void springContext_registersStrictRule_freezesRegistry_andRegistersInsertListener() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(ScopeConditionRegistryConfiguration.class, UserDataPermissionConfig.class);
            context.refresh();

            // 1) UserDataPermissionConfig bean 被扫描
            assertNotNull(context.getBean(UserDataPermissionConfig.class), "UserDataPermissionConfig 必须被扫描为 bean");

            // 2) exact:sys_api_key 的 STRICT 规则已注册
            ScopeRule rule = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
            assertNotNull(rule, "启动后必须已注册 exact:sys_api_key 规则");
            assertEquals(ScopeMode.REPLACE, rule.mode(), "个人域规则必须是 REPLACE");
            assertEquals(ScopeNullPolicy.DENY, rule.nullPolicy(), "个人域规则必须是 DENY（STRICT）");
            assertTrue(rule.provider() instanceof UserScopeProvider, "provider 必须是 UserScopeProvider");

            // 3) 启动完成后规则表已冻结（运行期再注册会抛 IllegalStateException）
            assertThrows(IllegalStateException.class,
                    () -> RuanDataPermissionDialect.registerScopeCondition(
                            ScopeRule.strict("exact:t_frozen_probe", (t, a) -> null)),
                    "启动完成后规则表必须冻结");

            // 4) INSERT 回填 listener 注册到 UserOwnedEntity
            boolean hasListener = FlexGlobalConfig.getDefaultConfig()
                    .getSupportedInsertListener(UserOwnedEntity.class).stream()
                    .anyMatch(l -> l instanceof UserOwnedInsertListener);
            assertTrue(hasListener, "UserOwnedInsertListener 必须注册到 UserOwnedEntity");
        }
        // 5) 上下文关闭后解锁：同一 JVM 第二次上下文可正常启动（幂等注册不抛）
        try (AnnotationConfigApplicationContext second = new AnnotationConfigApplicationContext()) {
            second.register(ScopeConditionRegistryConfiguration.class, UserDataPermissionConfig.class);
            second.refresh();
            assertNotNull(RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY));
        }
    }
}
