package com.ruanzh.auth.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 通用接口权限码注解（web 会话与 API Key 共用）。
 *
 * <p>用于标注端点所需的三段式权限码（如 {@code pm:module:access}）：</p>
 * <ul>
 *     <li>web 请求：由 {@code RequirePermissionInterceptor}(95) 读 {@code LoginAccountContext}
 *         快照判定账号权限（superAdmin / 全串 {@code "*"} 通配放行），不替换 Sa-Token 会话体系；</li>
 *     <li>API Key 请求：先判 {@code code ∈ key.allowedPermissionCodes}（key 侧上限，超管 {@code "*"}
 *         不穿透），再判账号权限；缺快照或 {@code ApiKeyIdentity} 一律 403 fail-closed；</li>
 *     <li>带本注解的 handler 必须同时带 {@code @OperationLog} 且不得使用 {@code @SaCheckPermission}，
 *         由 {@code ApiKeyEndpointRegistry} 启动扫描 fail-fast；带本注解即进入 API Key 端点白名单。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 三段式权限码，例如 {@code pm:module:access}、{@code pm:project:create}。
     */
    String value();
}
