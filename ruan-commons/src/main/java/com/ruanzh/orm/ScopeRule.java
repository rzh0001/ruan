package com.ruanzh.orm;

/**
 * 一条范围条件注册规则：表模式 + provider + 模式 + 空结果策略。
 *
 * <p>由 {@link RuanDataPermissionDialect#registerScopeCondition(ScopeRule)} 注册；同一张表只取优先级最高的一条
 * 规则（exact 优先；prefix 之间不允许相互重叠，重叠在启动 freeze 时 fail-fast），不隐式叠加多条（需要多层叠加时用一个 {@code COMBINE} provider
 * 在内部组合条件）。</p>
 *
 * @param pattern   表模式（exact / prefix）
 * @param provider  条件提供者
 * @param mode      模式（REPLACE 接管 / COMBINE 叠加 legacy）
 * @param nullPolicy provider 返回 null 时的策略（FALLBACK_GLOBAL / DENY）
 * @author ruanzh
 * @since 1.0
 */
public record ScopeRule(ScopeTablePattern pattern,
                   ScopeConditionProvider provider,
                   ScopeMode mode,
                   ScopeNullPolicy nullPolicy) {

    public ScopeRule {
        if (pattern == null) {
            throw new IllegalArgumentException("pattern 不能为空");
        }
        if (provider == null) {
            throw new IllegalArgumentException("provider 不能为空");
        }
        if (mode == null) {
            throw new IllegalArgumentException("mode 不能为空");
        }
        if (nullPolicy == null) {
            throw new IllegalArgumentException("nullPolicy 不能为空");
        }
    }

    /**
     * 个人域常用组合：{@code REPLACE + DENY}（provider 永不返回 null；返回 null/异常 → 1=0）。
     */
    public static ScopeRule strict(String pattern, ScopeConditionProvider provider) {
        return new ScopeRule(ScopeTablePattern.parse(pattern), provider, ScopeMode.REPLACE, ScopeNullPolicy.DENY);
    }

    /**
     * 项目域等允许超管例外的场景：{@code REPLACE + FALLBACK_GLOBAL}（返回 null 回落 legacy）。
     */
    public static ScopeRule replaceFallback(String pattern, ScopeConditionProvider provider) {
        return new ScopeRule(ScopeTablePattern.parse(pattern), provider, ScopeMode.REPLACE, ScopeNullPolicy.FALLBACK_GLOBAL);
    }

    /**
     * 叠加：{@code COMBINE + FALLBACK_GLOBAL}（legacy 之上 AND provider 条件；provider 返回 null 时保持 legacy）。
     */
    public static ScopeRule combine(String pattern, ScopeConditionProvider provider) {
        return new ScopeRule(ScopeTablePattern.parse(pattern), provider, ScopeMode.COMBINE, ScopeNullPolicy.FALLBACK_GLOBAL);
    }
}
