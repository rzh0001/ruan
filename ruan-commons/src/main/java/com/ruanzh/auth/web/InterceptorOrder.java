package com.ruanzh.auth.web;

/**
 * 鉴权拦截器顺序常量（值越小越先执行）。
 *
 * <p>集中定义 {@code SaTokenConfiguration} 注册的拦截器 order，避免注册处与测试各写一份魔法数字。
 * 顺序语义：API Key 认证 → 登录上下文绑定 → 权限码校验 → 登录校验 → 强制改密。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class InterceptorOrder {

    private InterceptorOrder() {
    }

    /** API Key 签名认证（{@code X-Api-Key}），必须最先执行，不带该头的请求直接放行。 */
    public static final int API_KEY = 85;

    /** 请求级登录上下文绑定，必须在权限校验与登录校验之前完成。 */
    public static final int LOGIN_ACCOUNT_CONTEXT = 90;

    /** {@code @RequirePermission} 权限码校验，位于上下文绑定之后、登录校验之前。 */
    public static final int REQUIRE_PERMISSION = 95;

    /** Sa-Token 登录校验（web 请求），API Key 请求在回调内直接放行。 */
    public static final int LOGIN = 100;

    /** 首登/密码过期强制改密拦截，必须在登录校验之后。 */
    public static final int MUST_CHANGE_PASSWORD = 110;
}
