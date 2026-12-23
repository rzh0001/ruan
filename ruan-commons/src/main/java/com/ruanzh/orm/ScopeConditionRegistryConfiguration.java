package com.ruanzh.orm;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 范围条件规则注册表的 Spring 生命周期收口：
 * <ul>
 *     <li>启动完成（所有单例初始化后，{@code @Configuration} 构造器已注册完规则）→
 *         {@link RuanDataPermissionDialect#freezeScopeConditionRules()}：打印规则清单、冲突 fail-fast、冻结；</li>
 *     <li>上下文关闭 → {@link RuanDataPermissionDialect#unfreezeScopeConditionRules()}：同一 JVM 内新建/
 *         刷新 Spring 上下文（测试、devtools refresh）时可以再次注册（幂等跳过已存在规则）。</li>
 * </ul>
 * 独立于 {@code MyBatisFlexConfiguration}，便于隔离测试（不引入方言/数据表注册的副作用）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class ScopeConditionRegistryConfiguration {

    @Bean
    public SmartInitializingSingleton scopeConditionRuleFreezer() {
        return RuanDataPermissionDialect::freezeScopeConditionRules;
    }

    @Bean
    public DisposableBean scopeConditionRuleUnfreezer() {
        return RuanDataPermissionDialect::unfreezeScopeConditionRules;
    }
}
