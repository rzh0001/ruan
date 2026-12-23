package com.ruanzh.orm;

/**
 * 范围条件规则在 provider 返回 {@code null}（或空渲染/异常被归一为 null）时的策略。
 *
 * <p>注意：{@code STRICT} 语义要求「provider 返回 null → 1=0」，使用 {@link #DENY}；
 * {@code FALLBACK_GLOBAL} 用于 PM 等「允许对超管/某类账户放行」的场景。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public enum ScopeNullPolicy {

    /** 回落全局 legacy 逻辑（超管/ALL 放行；非超管 dept/owner/未注册表 1=0）。 */
    FALLBACK_GLOBAL,

    /** 失败关闭：注入 {@code 1 = 0}（超管/ALL 也不放行）。个人域（STRICT）必须用本策略。 */
    DENY
}
