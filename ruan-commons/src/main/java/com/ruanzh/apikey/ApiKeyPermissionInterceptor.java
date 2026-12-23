package com.ruanzh.apikey;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * {@code @ApiKeyPermission} 权限码校验拦截器（order 95：在 {@code LoginAccountContextInterceptor}(90)
 * 绑定快照之后、{@code SaInterceptor}(100) 之前）。
 *
 * <p>读 {@link LoginAccountContext} 快照中的 {@link LoginAccount#getPermissions()} 判定系统域权限码，
 * web 会话与 API Key 请求都生效。缺快照（登录态解析失败、非 web 上下文）一律 fail-closed 拒绝；
 * 权限集合缺失或不含该码同样拒绝。与 {@code @SaCheckPermission} 同一 handler 只用一种（本拦截器只处理
 * 标注了 {@code @ApiKeyPermission} 的 handler）。</p>
 *
 * <p><b>重要-7（superAdmin 通配）</b>：{@code SaTokenStpInterface} 对超管返回 {@code ["*"]} 通配，
 * 但本拦截器原先只做 {@code permissions.contains(code)} 字面量比对，超管在权限集合为 {@code ["*"]} 时
 * 反而拿不到 {@code sys:apikey:manage}（快照权限集未展开）。现统一为：</p>
 * <ul>
 *     <li>{@link LoginAccount#isSuperAdmin()} 为 true（roles 含 {@code admin}，与
 *         {@code PermissionLoadServiceImpl} 的计算口径一致）→ 视为通配权限，放行任意 {@code @ApiKeyPermission}；</li>
 *     <li>权限集合含 {@code "*"}（Sa-Token 通配语义）→ 同样视为通配，放行；</li>
 *     <li>其余仍按字面量比对（非超管的「系统管理员」角色：持有 {@code sys:apikey:manage} 权限码即可，
 *         不要求 admin 角色）。</li>
 * </ul>
 * <p>{@code "*"} 只认「全串等值 {@code *}」——不做前缀/通配符匹配，避免权限字符串子串误判。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class ApiKeyPermissionInterceptor implements HandlerInterceptor {

    /** Sa-Token 通配权限标记（与 {@code SaTokenStpInterface.getPermissionList} 对超管返回的 {@code "*"} 一致）。 */
    public static final String WILDCARD = "*";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        ApiKeyPermission permission = resolve(handlerMethod);
        if (permission == null) {
            return true;
        }
        String code = permission.value();
        if (code == null || code.isBlank()) {
            throw ApiKeyAuthException.forbidden("权限码为空");
        }
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot == null || !snapshot.loggedIn() || snapshot.loginAccount() == null) {
            // fail-closed：缺快照不能放行
            throw ApiKeyAuthException.forbidden("未登录或缺少登录账户快照，无权访问");
        }
        LoginAccount account = snapshot.loginAccount();
        if (hasApiKeyPermission(account, code)) {
            return true;
        }
        throw ApiKeyAuthException.forbidden("无操作权限: " + code);
    }

    /**
     * 判定是否具备指定系统域权限码（重要-7：超管 / 权限集合含 {@code *} 通配 → 放行）。
     *
     * @param account 登录账户快照（非空）
     * @param code    权限码（非空）
     * @return true=有权限
     */
    static boolean hasApiKeyPermission(LoginAccount account, String code) {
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

    private static ApiKeyPermission resolve(HandlerMethod handlerMethod) {
        ApiKeyPermission permission = AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getMethod(), ApiKeyPermission.class);
        if (permission == null && handlerMethod.getBeanType() != null) {
            permission = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), ApiKeyPermission.class);
        }
        return permission;
    }
}
