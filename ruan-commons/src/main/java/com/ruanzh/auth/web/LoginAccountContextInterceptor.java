package com.ruanzh.auth.web;

import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.context.LoginAccountContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 请求级登录账户缓存拦截器。
 *
 * <p>在请求进入控制器前解析一次登录态/LoginAccount 并写入 {@link LoginAccountContext}，
 * 请求内所有 SQL 的数据权限方言直接读取该快照，不再逐条 SQL 调 Sa-Token（Redis 往返）。
 * 请求结束（含异常）时在 {@code afterCompletion} 清理 ThreadLocal，避免线程复用串号。</p>
 *
 * <p><b>API Key 请求（{@code ApiKeyInterceptor}，order 85）：</b>preHandle 先 {@code clear()} 清残留；
 * 若请求属性带 {@link ApiKeyAuth#ATTR_API_KEY_IDENTITY}（已通过 API Key 认证，不建 Sa-Token 会话），
 * 直接 {@code bind(快照)} 返回 true（不调用 {@code resolveAndBind()}，避免 Sa-Token 匿名态把
 * API Key 身份覆盖成「未登录」）；否则走原 {@code resolveAndBind()} 逻辑。</p>
 *
 * <p>必须注册在 Sa-Token 鉴权拦截器之前/同阶段（本拦截器本身不鉴权，鉴权仍由 SaInterceptor 负责），
 * 只解析不阻断。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class LoginAccountContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 先清残留再解析：解析抛异常（如 Redis 故障）时不会留下上一次请求的旧快照
        LoginAccountContext.clear();
        // API Key 请求：ApiKeyInterceptor（85）已加载 LoginAccount 快照并写入请求属性，
        // 直接 bind，不调 resolveAndBind（不建 Sa-Token 会话，也不读会话）
        ApiKeyIdentity identity = apiKeyIdentity(request);
        if (identity != null) {
            // 快照标记 apiKey=true（不建 Sa-Token 会话，写会话方法对该快照禁止调用）
            LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, identity.loginAccount(), true));
            return true;
        }
        try {
            LoginAccountContext.resolveAndBind();
            return true;
        } catch (RuntimeException e) {
            // 解析失败（如 Redis 故障）：不干净降级为未登录，按原故障语义向上抛出
            LoginAccountContext.clear();
            throw e;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        loginAccountContextClear();
    }

    /** 单独方法便于测试替换/观察清理时机。 */
    protected void loginAccountContextClear() {
        LoginAccountContext.clear();
    }

    /** 请求是否为已通过 API Key 认证的身份快照（无请求对象 / 无属性时返回 null）。 */
    private static ApiKeyIdentity apiKeyIdentity(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        Object attribute = request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY);
        return attribute instanceof ApiKeyIdentity identity ? identity : null;
    }
}
