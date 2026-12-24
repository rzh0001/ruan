package com.ruanzh.user.config;

import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.orm.ScopeTablePattern;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 范围条件规则测试隔离辅助（仅测试用）：按注册原实例对称注销，并恢复测试开始前的既有规则。
 *
 * <p>{@link RuanDataPermissionDialect#SCOPE_RULES} 是 JVM 级静态注册表，测试通过
 * {@code registerScopeCondition} 直接或经 {@code new XxxDataPermissionConfig()} / Spring 上下文间接注册后，
 * 若未用<strong>同一规则实例</strong>注销，会按表模式泄漏到后续测试（表现为「重复注册相同的表模式」）。
 * 本辅助统一记录本测试注册的原实例与被测模式上的既有实例，在 {@code @AfterEach} 逐个对称注销并恢复，
 * 不依赖 lambda/record 的 equals 匹配，也不硬编码表名或类名。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class ScopeRuleTestIsolation {

    private final List<ScopeRule> registeredRules = new ArrayList<>();
    private final Map<String, ScopeRule> existingByPattern = new LinkedHashMap<>();

    /**
     * 模式归一化键：{@link ScopeTablePattern} 未重写 equals/hashCode，不能以对象作 Map 键，
     * 否则同一模式的两次 parse 会被当成不同键。
     */
    private static String patternKey(ScopeTablePattern pattern) {
        return pattern.kind() == ScopeTablePattern.Kind.EXACT
                ? "exact:" + pattern.text()
                : "prefix:" + pattern.text() + "*";
    }

    /**
     * 记录指定模式下测试开始前的既有规则并解锁注册表，供本测试按该模式注册临时规则。
     * 重复调用幂等；既有规则以原实例保存，清理时原样恢复。
     *
     * @param patternSpec 表模式串（如 {@code exact:表名} / {@code prefix:前缀*}）
     */
    public void captureExistingAndUnfreeze(String patternSpec) {
        ScopeTablePattern pattern = ScopeTablePattern.parse(patternSpec);
        String key = patternKey(pattern);
        if (!existingByPattern.containsKey(key)) {
            ScopeRule existing = RuanDataPermissionDialect.findScopeRule(patternSpec);
            if (existing != null) {
                RuanDataPermissionDialect.unregisterScopeCondition(existing);
            }
            // 必须显式 put（含 null）：测试开始前该模式无规则时，@AfterEach 仍需清理该模式上的残留规则
            existingByPattern.put(key, existing);
        }
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
    }

    /**
     * 注册规则并记录其原实例，供清理时按同一实例注销。
     *
     * @param rule 待注册规则
     */
    public void register(ScopeRule rule) {
        registeredRules.add(rule);
        RuanDataPermissionDialect.registerScopeCondition(rule);
    }

    /**
     * 按原实例注销规则并移出跟踪列表（用于测试中途替换规则）。
     *
     * @param rule 已注册的规则原实例
     */
    public void unregister(ScopeRule rule) {
        RuanDataPermissionDialect.unregisterScopeCondition(rule);
        registeredRules.remove(rule);
    }

    /**
     * 清理本测试留下的全部规则并恢复既有规则；可重复调用（幂等）。
     * 按「先注销本测试登记的原实例 → 再按已捕获模式清理残留实例 → 恢复原既有实例」顺序执行，
     * 同时覆盖经配置构造器 / Spring 上下文间接注册而未经 {@link #register(ScopeRule)} 的规则。
     */
    public void cleanup() {
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
        for (int index = registeredRules.size() - 1; index >= 0; index--) {
            RuanDataPermissionDialect.unregisterScopeCondition(registeredRules.get(index));
        }
        registeredRules.clear();
        for (Map.Entry<String, ScopeRule> entry : existingByPattern.entrySet()) {
            ScopeRule current = RuanDataPermissionDialect.findScopeRule(entry.getKey());
            if (current != null) {
                RuanDataPermissionDialect.unregisterScopeCondition(current);
            }
            if (entry.getValue() != null) {
                RuanDataPermissionDialect.registerScopeCondition(entry.getValue());
            }
        }
        existingByPattern.clear();
    }
}
