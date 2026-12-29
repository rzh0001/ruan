package com.ruanzh.auth.web;

import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * {@code @RequirePermission} 权限码校验拦截器（order 95：在 {@code LoginAccountContextInterceptor}(90)
 * 绑定快照之后、{@code SaInterceptor}(100) 之前）。
 *
 * <p><b>API Key 请求（{@code AUTH_TYPE=apikey}）</b>：</p>
 * <ol>
 *     <li>无 {@code @RequirePermission} → 403（守住 {@code /api/user/apikey/**} 自管端点，API Key 不可管理自身）；</li>
 *     <li>缺 {@link ApiKeyIdentity} 或缺 {@link LoginAccountContext.Snapshot} → 403 fail-closed；</li>
 *     <li><b>先判 key 侧</b> {@code code ∈ identity.allowedPermissionCodes}（严格字面量，超管 {@code "*"} 不穿透、空集拒绝）；</li>
 *     <li><b>再判账号权限</b>（允许 superAdmin / 全串 {@code "*"}）。</li>
 * </ol>
 *
 * <p><b>web 请求</b>维持原逻辑：只判账号权限（无注解放行，缺快照 fail-closed），不替换 Sa-Token 会话、
 * 不每请求 {@code StpUtil.login}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class RequirePermissionInterceptor implements HandlerInterceptor {

    /** Sa-Token 通配权限标记（与 {@code SaTokenStpInterface.getPermissionList} 对超管返回的 {@code "*"} 一致）。 */
    public static final String WILDCARD = "*";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequirePermission permission = ApiKeyEndpointRegistry.requirePermissionOf(handlerMethod);
        boolean apiKeyRequest = isApiKeyRequest(request);
        if (permission == null) {
            if (apiKeyRequest) {
                throw ApiKeyAuthException.forbidden("API Key 不可访问该端点");
            }
            return true;
        }
        String code = permission.value();
        if (code == null || code.isBlank()) {
            throw ApiKeyAuthException.forbidden("权限码为空");
        }
        if (apiKeyRequest) {
            ApiKeyIdentity identity = identityOf(request);
            if (identity == null) {
                throw ApiKeyAuthException.forbidden("API Key 身份缺失");
            }
            // key 侧先判：超管 "*" 不穿透，空集 fail-closed
            if (!identity.allows(code.trim())) {
                throw ApiKeyAuthException.forbidden("API Key 无此接口权限码: " + code.trim());
            }
        }
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot == null || !snapshot.loggedIn() || snapshot.loginAccount() == null) {
            // fail-closed：缺快照不能放行
            throw ApiKeyAuthException.forbidden("未登录或缺少登录账户快照，无权访问");
        }
        LoginAccount account = snapshot.loginAccount();
        if (hasRequirePermission(account, code.trim())) {
            return true;
        }
        throw ApiKeyAuthException.forbidden("无操作权限: " + code.trim());
    }

    /** 判定请求是否为 API Key 认证（优先请求属性 AUTH_TYPE，兼容 RequestContextHolder）。 */
    private static boolean isApiKeyRequest(HttpServletRequest request) {
        if (request != null && ApiKeyAuth.AUTH_TYPE_APIKEY.equals(request.getAttribute(ApiKeyAuth.ATTR_AUTH_TYPE))) {
            return true;
        }
        return ApiKeyIdentity.isApiKeyRequest();
    }

    /** 取当前请求的 API Key 身份（优先请求属性，兼容 RequestContextHolder）。 */
    private static ApiKeyIdentity identityOf(HttpServletRequest request) {
        if (request != null) {
            Object value = request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY);
            if (value instanceof ApiKeyIdentity identity) {
                return identity;
            }
        }
        return ApiKeyIdentity.current();
    }

    /**
     * 判定是否具备指定权限码（超管 / 权限集合含 {@code "*"} 通配 → 放行）。
     *
     * @param account 登录账户快照（非空）
     * @param code    权限码（非空）
     * @return true=有权限
     */
    public static boolean hasRequirePermission(LoginAccount account, String code) {
        if (account == null || code == null || code.isBlank()) {
            return false;
        }
        if (Boolean.TRUE.equals(account.getSuperAdmin())) {
            return true;
        }
        java.util.Set<String> permissions = account.getPermissions();
        if (permissions == null || permissions.isEmpty()) {
            return false;
        }
        return permissions.contains(code) || permissions.contains(WILDCARD);
    }
}
