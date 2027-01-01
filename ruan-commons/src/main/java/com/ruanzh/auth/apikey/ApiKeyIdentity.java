package com.ruanzh.auth.apikey;

import com.ruanzh.common.LoginAccount;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Set;
import java.util.UUID;

/**
 * API Key 认证通过后写入请求属性的身份对象。
 *
 * <p>包含公开标识（审计/日志可落）、绑定的账号与加载好的 {@link LoginAccount} 快照
 * （供 {@code LoginAccountContextInterceptor} 直接 {@code bind}，不建 Sa-Token 会话）、
 * 以及该 key 允许的「三段式接口权限码」上限 {@code allowedPermissionCodes}。</p>
 *
 * <p>既供 order 95 {@link com.ruanzh.auth.web.RequirePermissionInterceptor} 读取，也供 Service 层
 * （项目域判权、owner 专属动作、系统域绕过分支）防绕过：{@link #allows(String)} 严格字面量比对，
 * 不允许 {@code "*"} 穿透，空集 fail-closed。</p>
 *
 * @param apiKeyId               sys_api_key.id
 * @param apiKeyPublic           公开标识 pk_...
 * @param accountId              绑定的 sys_account.id
 * @param loginAccount           已构建的登录账户快照（权限/角色/部门）
 * @param allowedPermissionCodes key 允许的三段式接口权限码上限
 * @author ruanzh
 * @since 1.0
 */
public record ApiKeyIdentity(UUID apiKeyId,
                             String apiKeyPublic,
                             UUID accountId,
                             LoginAccount loginAccount,
                             Set<String> allowedPermissionCodes) {

    public ApiKeyIdentity {
        allowedPermissionCodes = allowedPermissionCodes == null ? Set.of() : Set.copyOf(allowedPermissionCodes);
    }

    /**
     * 当前请求是否由 API Key 认证通过（读请求属性 {@link ApiKeyAuth#ATTR_API_KEY_IDENTITY}）。
     *
     * <p>无请求上下文（定时任务、纯单测）返回 false，走原 web 链路。</p>
     */
    public static boolean isApiKeyRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            var request = servletAttributes.getRequest();
            return ApiKeyAuth.AUTH_TYPE_APIKEY.equals(request.getAttribute(ApiKeyAuth.ATTR_AUTH_TYPE))
                    || current() != null;
        }
        return false;
    }

    /** 读取当前请求的 {@link ApiKeyIdentity}；缺失或非 API Key 请求返回 null。 */
    public static ApiKeyIdentity current() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            Object value = servletAttributes.getRequest().getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY);
            if (value instanceof ApiKeyIdentity identity) {
                return identity;
            }
        }
        return null;
    }

    /**
     * key 侧权限码上限判定：严格字面量包含，超管 {@code "*"} 不穿透、空集 fail-closed。
     *
     * @param code 三段式权限码
     * @return true=允许该权限码
     */
    public boolean allows(String code) {
        if (code == null || code.isBlank() || allowedPermissionCodes == null || allowedPermissionCodes.isEmpty()) {
            return false;
        }
        return allowedPermissionCodes.contains(code);
    }
}
