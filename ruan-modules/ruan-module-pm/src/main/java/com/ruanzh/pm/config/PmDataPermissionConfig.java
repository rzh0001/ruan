package com.ruanzh.pm.config;

import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.orm.ScopeTablePattern;
import com.ruanzh.pm.permission.PmProjectScopeProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * PM 模块数据权限配置：以 {@code prefix:pm_*} + {@code REPLACE + FALLBACK_GLOBAL} 注册
 * {@link PmProjectScopeProvider}（对齐 PR#10 表模式规则扩展点）。
 *
 * <p><b>注册规则</b>：{@code ScopeRule.replaceFallback("pm_*", new PmProjectScopeProvider())}。
 * 表模式只支持 {@code exact}/{@code prefix}（不做 glob/正则）：{@code pm_*} 前缀与其它模块
 * （{@code user_*}、{@code exact:sys_api_key}）不重叠，启动 {@code freezeScopeConditionRules()}
 * 时由方言做冲突检测（同表多命中 fail-fast）。provider <b>永不返回 null</b>：放行用非空恒真
 * {@code 1 = 1}，缺失/异常一律失败关闭 {@code 1 = 0}（避免 {@code FALLBACK_GLOBAL} 下回落 legacy
 * 对未注册 dept/owner 的 {@code pm_} 表注入 {@code 1 = 0} 的语义冲突）。</p>
 *
 * <p><b>幂等</b>：同一 JVM 内二次 Spring 上下文（测试/refresh）可能已存在该 prefix 规则（注册表可能
 * 已冻结），构造时先查已注册规则，已含 {@link PmProjectScopeProvider} 的 {@code pm_*} prefix 规则则跳过；
 * 已注册但 provider 非本模块 provider 时启动断言失败（防止规则被其它 provider 占位）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Configuration
public class PmDataPermissionConfig {

    /** 项目域表模式：prefix {@code pm_*}（11 张 pm_ 表）。 */
    public static final String PM_TABLE_PATTERN = "prefix:pm_*";

    private static final PmProjectScopeProvider PM_SCOPE_PROVIDER = new PmProjectScopeProvider();

    /** 项目域注册规则：REPLACE + FALLBACK_GLOBAL（超管/管理码例外由 provider 显式返回 1=1）。 */
    public static final ScopeRule PM_SCOPE_RULE = ScopeRule.replaceFallback(PM_TABLE_PATTERN, PM_SCOPE_PROVIDER);

    public PmDataPermissionConfig() {
        registerPmScopeRuleOnce();
    }

    /** 获取已注册的项目域 provider 实例（测试对称注销用）。 */
    public static PmProjectScopeProvider pmScopeProvider() {
        return PM_SCOPE_PROVIDER;
    }

    /** 获取已注册的项目域规则实例（测试对称注销用）。 */
    public static ScopeRule pmScopeRule() {
        return PM_SCOPE_RULE;
    }

    /**
     * 启动断言：{@code prefix:pm_*} 规则必须已注册且 provider 是 {@link PmProjectScopeProvider}。
     *
     * @throws IllegalStateException 规则缺失或被其它 provider 占位
     */
    public static void assertPmScopeRuleRegistered() {
        ScopeRule rule = RuanDataPermissionDialect.findScopeRule(PM_TABLE_PATTERN);
        if (rule == null) {
            throw new IllegalStateException("[PM 项目域] 启动校验失败：缺少 " + PM_TABLE_PATTERN
                    + " 范围条件规则（PmProjectScopeProvider 未注册）");
        }
        if (!(rule.provider() instanceof PmProjectScopeProvider)) {
            throw new IllegalStateException("[PM 项目域] 启动校验失败：" + PM_TABLE_PATTERN
                    + " 规则 provider 必须是 " + PmProjectScopeProvider.class.getSimpleName()
                    + "，实际=" + rule.provider().getClass().getName());
        }
    }

    /**
     * 启动完成后断言项目域规则已注册（{@code SmartInitializingSingleton}：所有单例初始化后、
     * 方言冻结规则前执行——与 commons 的 {@code ScopeConditionRegistryConfiguration} 同阶段）。
     */
    @Bean
    public SmartInitializingSingleton pmScopeRuleStartupAssertion() {
        return PmDataPermissionConfig::assertPmScopeRuleRegistered;
    }

    /**
     * 幂等注册：已存在 {@code prefix:pm_*} 规则则跳过（同 JVM 二次上下文/测试残留；重复注册会因
     * 「同 pattern 已存在」报错或注册表已冻结）。已存在但非本模块 provider 时由启动断言失败。
     */
    private static synchronized void registerPmScopeRuleOnce() {
        ScopeRule existing = RuanDataPermissionDialect.findScopeRule(PM_TABLE_PATTERN);
        if (existing != null) {
            return;
        }
        RuanDataPermissionDialect.registerScopeCondition(PM_SCOPE_RULE);
        log.info("[PM 项目域] 注册范围条件规则: pattern={}, mode={}, nullPolicy={}",
                ScopeTablePattern.parse(PM_TABLE_PATTERN).raw(), PM_SCOPE_RULE.mode(), PM_SCOPE_RULE.nullPolicy());
    }
}
