package com.ruanzh.apikey;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * API Key scope 标注（模块注册制）。
 *
 * <p>各业务模块给自己的 API Key 可达端点标注允许的 scope（技术白名单），基建层在启动时统一收集到
 * {@link ApiScopeRegistry}。判定：取 handler 上全部 {@code @ApiScope} 的并集与 {@code key.scopes}
 * 交集非空即通过；未注册（无任何 {@code @ApiScope}）的端点一律 403（默认拒绝）。</p>
 *
 * <p>scope 只窄不宽：命中只代表「该 key 可调用此接口」，业务权限仍走各模块权限体系
 * （带 {@code @ApiScope} 的 handler 必须同时有权限注解，由注册表启动校验）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(ApiScopes.class)
public @interface ApiScope {

    /**
     * scope 标识，例如 {@code file:upload}、{@code orders:read}；具体值由各模块定义。
     */
    String value();
}
