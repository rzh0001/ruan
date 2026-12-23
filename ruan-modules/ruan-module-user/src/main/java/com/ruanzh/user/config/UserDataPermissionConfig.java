package com.ruanzh.user.config;

import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.base.UserOwnedEntity;
import com.ruanzh.user.base.UserOwnedInsertListener;
import com.ruanzh.user.provider.UserScopeProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.filter.AnnotationTypeFilter;

import java.util.List;

/**
 * 用户个人域数据权限配置（模块启动时注册强制扩展点 + INSERT 回填监听器）。
 *
 * <p><b>注册内容：</b></p>
 * <ul>
 *     <li>{@link UserScopeProvider}：以 <b>STRICT</b>（{@code REPLACE + DENY}）按 {@code exact sys_api_key}
 *         注册——对个人域表强制注入 {@code account_id = 当前登录账户}，超管/ALL 也不例外；</li>
 *     <li>{@link UserOwnedInsertListener}：{@link UserOwnedEntity} 插入时自动回填 {@code accountId}，
 *         无登录上下文失败关闭。</li>
 * </ul>
 *
 * <p><b>幂等：</b>重复构造（如测试中多次 new 本配置）不会重复注册——重复注册同一模式会报错，
 * 所以先检查是否已注册（{@code RuanDataPermissionDialect.scopeConditionRuleCount()} / 规则表已含该规则）；
 * insert listener 注册前先检查是否已存在于
 * {@code FlexGlobalConfig.getSupportedInsertListener(UserOwnedEntity.class)}。</p>
 *
 * <p><b>测试清理：</b>{@code RuanDataPermissionDialect.unregisterScopeCondition(rule)}
 * 可注销；provider 实例可通过 {@link #userScopeProvider()} 获取同一实例。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Configuration
public class UserDataPermissionConfig {

    private static final UserScopeProvider USER_SCOPE_PROVIDER = new UserScopeProvider();
    private static final UserOwnedInsertListener USER_OWNED_INSERT_LISTENER = new UserOwnedInsertListener();

    /** 个人域注册规则：STRICT（REPLACE + DENY），精确表 sys_api_key（表名保留历史前缀）。 */
    private static final ScopeRule USER_SCOPE_RULE = ScopeRule.strict(
            "exact:" + UserScopeProvider.SYS_API_KEY, USER_SCOPE_PROVIDER);

    public UserDataPermissionConfig() {
        // 用户个人域（个人隐私域）：按表模式 STRICT 注册（超管/ALL 也注入，null/异常 → 1=0）
        registerUserScopeRuleOnce();

        // INSERT 自动回填 listener：注册到 UserOwnedEntity（isAssignableFrom 匹配子类，如 UserApiKey）
        registerInsertListenerOnce();
    }

    /** 获取已注册的个人域 provider 实例（测试对称注销用：unregisterScopeCondition 同一规则实例）。 */
    public static UserScopeProvider userScopeProvider() {
        return USER_SCOPE_PROVIDER;
    }

    /** 获取已注册的个人域规则实例（测试对称注销用）。 */
    public static ScopeRule userScopeRule() {
        return USER_SCOPE_RULE;
    }

    /**
     * 幂等注册：已注册同规则（同 pattern）则跳过——同一 JVM 内二次 Spring 上下文（测试/refresh）时
     * 注册表可能已冻结，但规则仍在；不重复注册也不抛异常。未注册时正常注册；已冻结且缺规则才报错。
     */
    private static synchronized void registerUserScopeRuleOnce() {
        ScopeRule existing = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
        if (existing != null) {
            // 同表 STRICT 规则已存在：必须是本模块的 UserScopeProvider（避免同名 STRICT 规则被其他 provider 占位）
            assertRuleIsUserScopeProvider(existing);
            return;
        }
        try {
            RuanDataPermissionDialect.registerScopeCondition(USER_SCOPE_RULE);
        } catch (IllegalArgumentException e) {
            // 重复注册同一 pattern（并发/已注册）→ 幂等跳过；其它注册错误照原样抛出
            if (e.getMessage() != null && e.getMessage().contains("重复注册相同的表模式")) {
                return;
            }
            throw e;
        }
    }

    /**
     * 校验个人域表 {@code sys_api_key} 上已注册的 exact 规则必须是 STRICT 且 provider 是
     * {@link UserScopeProvider}（防止同名 STRICT 规则被其他 provider 占位，导致启动校验被跳过）。
     *
     * @throws IllegalStateException 规则缺失/非 STRICT/provider 不是 UserScopeProvider
     */
    public static void assertUserScopeProviderRegistered() {
        RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:" + UserScopeProvider.SYS_API_KEY);
        ScopeRule rule = RuanDataPermissionDialect.findExactRule("exact:" + UserScopeProvider.SYS_API_KEY);
        assertRuleIsUserScopeProvider(rule);
    }

    private static void assertRuleIsUserScopeProvider(ScopeRule rule) {
        if (rule == null || !(rule.provider() instanceof UserScopeProvider)) {
            throw new IllegalStateException("[个人域] 启动校验失败：exact:" + UserScopeProvider.SYS_API_KEY
                    + " 的 STRICT 规则 provider 必须是 " + UserScopeProvider.class.getSimpleName()
                    + "，实际=" + (rule == null ? "null" : rule.provider().getClass().getName()));
        }
    }

    /** 获取已注册的 INSERT 回填监听器实例（测试用）。 */
    public static UserOwnedInsertListener insertListener() {
        return USER_OWNED_INSERT_LISTENER;
    }

    /**
     * 启动断言：个人域 STRICT 规则必须在上下文启动完成时已注册（{@code REPLACE + DENY} 的
     * {@code exact:sys_api_key}），否则启动失败（不安全的缺失配置绝不允许带病启动）；
     * 同时扫描所有 {@code @Table} 的 {@link UserOwnedEntity} 子类，要求每张个人域表都有
     * STRICT exact 规则（新建 UserOwnedEntity 子类忘注册 STRICT 规则 → 启动失败）。
     */
    @Bean
    public SmartInitializingSingleton userScopeRuleStartupAssertion() {
        return () -> {
            assertUserScopeProviderRegistered();
            assertAllUserOwnedTablesHaveStrictRule();
        };
    }

    /**
     * 扫描 {@code @Table} 标注的 {@link UserOwnedEntity} 子类，逐表校验已注册 STRICT（{@code REPLACE + DENY}）
     * exact 规则——防止新建个人域实体忘注册规则导致「只有 insert 回填，无行级过滤（超管/ALL 绕过 legacy）」。
     *
     * @throws IllegalStateException 任一个人域表没有 STRICT exact 规则
     */
    public static void assertAllUserOwnedTablesHaveStrictRule() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Table.class));
        var candidates = scanner.findCandidateComponents("com.ruanzh");
        for (BeanDefinition bd : candidates) {
            String className = bd.getBeanClassName();
            if (className == null) {
                continue;
            }
            try {
                Class<?> clazz = Class.forName(className, false, UserDataPermissionConfig.class.getClassLoader());
                if (clazz != UserOwnedEntity.class && UserOwnedEntity.class.isAssignableFrom(clazz)) {
                    TableInfo tableInfo = TableInfoFactory.ofEntityClass(clazz);
                    RuanDataPermissionDialect.assertStrictExactRuleRegistered("exact:" + tableInfo.getTableName());
                }
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("扫描个人域实体失败: " + className, e);
            }
        }
    }

    /** 幂等注册：FlexGlobalConfig 的 insert listener 列表是公开 Map，重复 add 会重复触发，先查后加。 */
    private static synchronized void registerInsertListenerOnce() {
        FlexGlobalConfig config = FlexGlobalConfig.getDefaultConfig();
        List<com.mybatisflex.annotation.InsertListener> listeners =
                config.getSupportedInsertListener(UserOwnedEntity.class);
        boolean already = listeners != null
                && listeners.stream().anyMatch(l -> l instanceof UserOwnedInsertListener);
        if (!already) {
            config.registerInsertListener(USER_OWNED_INSERT_LISTENER, UserOwnedEntity.class);
            log.info("[个人域] 注册 INSERT 回填监听器: target={}", UserOwnedEntity.class.getSimpleName());
        }
    }
}
