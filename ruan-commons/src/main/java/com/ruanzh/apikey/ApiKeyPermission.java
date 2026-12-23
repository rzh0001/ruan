package com.ruanzh.apikey;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * API Key 系统域权限码注解。
 *
 * <p>用于标注「API Key 可达端点需要的系统域权限码」，读 {@code LoginAccountContext} 快照判定
 * （web 会话与 API Key 请求都生效）。缺少快照时 fail-closed（拒绝）。
 * 与 {@code @SaCheckPermission} 在同一 handler 上只用一种。</p>
 *
 * <p><b>superAdmin 通配语义（重要-7）</b>：{@code ApiKeyPermissionInterceptor} 的判定为
 * 「{@code LoginAccount.isSuperAdmin()}（roles 含 {@code admin}）或权限集合含 {@code "*"} → 放行任意
 * {@code @ApiKeyPermission}；否则按权限码字面量比对」。非超管的系统管理员角色只要被授予
 * {@code sys:apikey:manage} 即可访问（不要求 admin 角色）——与 {@code SaTokenStpInterface}
 * 对超管返回 {@code ["*"]} 的口径一致。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiKeyPermission {

    /**
     * 系统域权限码，例如 {@code sys:apikey:manage}。
     */
    String value();
}
