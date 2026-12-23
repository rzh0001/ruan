package com.ruanzh.orm;

/**
 * 范围条件规则的模式（provider 条件与全局 legacy 逻辑的关系）。
 *
 * @author ruanzh
 * @since 1.0
 */
public enum ScopeMode {

    /**
     * 接管：provider 条件<strong>替换</strong>该表的 legacy 逻辑（不再叠加 dept/owner、超管/ALL 也不跳过）；
     * provider 返回 null 时按 {@link ScopeNullPolicy} 处理。
     */
    REPLACE,

    /**
     * 叠加：先按 legacy 算出该表条件（超管/ALL 的 legacy 条件为 null），再 AND provider 的非空条件。
     * 超管/ALL 在 COMBINE 下仍受 provider 条件约束；若想对超管放行，由 provider 显式返回 null。
     */
    COMBINE
}
