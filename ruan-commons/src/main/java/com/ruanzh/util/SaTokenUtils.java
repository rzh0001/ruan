package com.ruanzh.util;
import java.util.UUID;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.SaTokenContextException;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.context.LoginAccountContext;

import java.util.List;
import java.util.Set;

/**
 * SaTokenUtils - 扩展Sa-Token工具类，增加权限相关方法
 *
 * <p><b>请求级身份贯通（API Key 认证）：</b>所有读方法<strong>优先读请求级快照
 * {@link LoginAccountContext#get()}</strong>（由 {@code LoginAccountContextInterceptor} 在请求入口
 * bind：web 请求来自 Sa-Token 会话，API Key 请求来自 {@code ApiKeyInterceptor} 加载的
 * {@link LoginAccount} 快照），快照存在时不调用 {@code StpUtil}（API Key 请求不建 Sa-Token 会话，
 * 会话读取只会拿到「未登录」）。快照存在且已登录但 {@code loginAccount == null} 时按无权限
 * 处理（fail-closed，不回落会话）。无快照（定时任务/@Async/单测）回退原有 {@code StpUtil} 实时逻辑。</p>
 *
 * <p><b>写会话方法</b>（{@link #updateLoginAccount(LoginAccount)}/{@link #clearPermissionCache()}）
 * 对 API Key 请求禁止调用（不建 Sa-Token 会话，写会话只会写到一个不存在的登录态上），
 * 检测到 API Key 快照（{@link LoginAccountContext.Snapshot#apiKey()}）直接忽略并记录告警。</p>
 *
 * @deprecated 建议使用 {@link PermissionUtils} 替代，后者接收显式的 {@link com.ruanzh.common.LoginAccount} 参数，
 *     避免隐式依赖 StpUtil Session，便于测试和职责分离。
 *     此类方法将逐步委派给 PermissionUtils，未来版本可能移除。
 *
 * @author ruanzh
 * @since 1.0
 */
@Deprecated
public class SaTokenUtils {

    /**
     * 获取当前登录用户ID（UUID）。优先读请求级快照；未登录或无法获取上下文时返回 null。
     */
    public static UUID getLoginIdAsUuid() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null) {
            if (!snapshot.loggedIn() || snapshot.loginAccount() == null) {
                return null;
            }
            return snapshot.loginAccount().getId();
        }
        try {
            Object id = StpUtil.getLoginId();
            if (id instanceof UUID u) {
                return u;
            }
            return UUID.fromString(String.valueOf(id));
        } catch (NotLoginException | SaTokenContextException e) {
            return null;
        }
    }

    /**
     * 获取当前登录账户：优先读请求级快照（API Key 请求不建 Sa-Token 会话）；无快照回退会话读取。
     */
    public static LoginAccount getLoginAccount() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null) {
            return snapshot.loggedIn() ? snapshot.loginAccount() : null;
        }
        return StpUtil.getSession().getModel(Constants.LOGIN_USER_KEY, LoginAccount.class);
    }

    public static UUID getLoginAccountId() {
        return getLoginIdAsUuid();
    }

    /**
     * 检查当前用户是否有指定权限
     *
     * @param permission 权限标识
     * @return 是否有权限
     */
    public static boolean hasPermission(String permission) {
        if (!isAuthenticated()) {
            return false;
        }
        LoginAccount loginAccount = getLoginAccount();
        if (loginAccount == null || loginAccount.getPermissions() == null) {
            return false;
        }
        return loginAccount.getPermissions().contains(permission);
    }

    /**
     * 检查当前用户是否有任一权限
     *
     * @param permissions 权限标识数组
     * @return 是否有权限
     */
    public static boolean hasAnyPermission(String... permissions) {
        if (!isAuthenticated() || permissions == null || permissions.length == 0) {
            return false;
        }
        LoginAccount loginAccount = getLoginAccount();
        if (loginAccount == null || loginAccount.getPermissions() == null) {
            return false;
        }
        Set<String> userPermissions = loginAccount.getPermissions();
        for (String permission : permissions) {
            if (userPermissions.contains(permission)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查当前用户是否有指定角色
     *
     * @param role 角色标识
     * @return 是否有角色
     */
    public static boolean hasRole(String role) {
        if (!isAuthenticated()) {
            return false;
        }
        LoginAccount loginAccount = getLoginAccount();
        if (loginAccount == null || loginAccount.getRoles() == null) {
            return false;
        }
        return loginAccount.getRoles().contains(role);
    }

    /**
     * 检查当前用户是否有任一角色
     *
     * @param roles 角色标识数组
     * @return 是否有角色
     */
    public static boolean hasAnyRole(String... roles) {
        if (!isAuthenticated() || roles == null || roles.length == 0) {
            return false;
        }
        LoginAccount loginAccount = getLoginAccount();
        if (loginAccount == null || loginAccount.getRoles() == null) {
            return false;
        }
        List<String> userRoles = loginAccount.getRoles();
        for (String role : roles) {
            if (userRoles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取当前用户可访问的部门ID列表
     *
     * @return 部门ID列表
     */
    public static List<UUID> getAccessibleDeptIds() {
        if (!isAuthenticated()) {
            return List.of();
        }
        LoginAccount loginAccount = getLoginAccount();
        if (loginAccount == null || loginAccount.getManagedDeptIds() == null) {
            return List.of();
        }
        return loginAccount.getManagedDeptIds();
    }

    /**
     * 检查当前用户是否为部门主管
     *
     * @return 是否为部门主管
     */
    public static boolean isDeptLeader() {
        if (!isAuthenticated()) {
            return false;
        }
        LoginAccount loginAccount = getLoginAccount();
        return loginAccount != null && Boolean.TRUE.equals(loginAccount.getIsDeptLeader());
    }

    /**
     * 获取当前用户的数据权限范围
     *
     * @return 数据权限范围值
     */
    public static Integer getDataScope() {
        if (!isAuthenticated()) {
            return null;
        }
        LoginAccount loginAccount = getLoginAccount();
        return loginAccount != null ? loginAccount.getDataScope() : null;
    }

    /**
     * 获取当前用户所属部门ID
     *
     * @return 部门ID
     */
    public static UUID getDeptId() {
        if (!isAuthenticated()) {
            return null;
        }
        LoginAccount loginAccount = getLoginAccount();
        return loginAccount != null ? loginAccount.getDeptId() : null;
    }

    /**
     * 检查当前用户是否可以访问指定部门的数据
     *
     * @param deptId 部门ID
     * @return 是否可以访问
     */
    public static boolean canAccessDept(UUID deptId) {
        if (!isAuthenticated() || deptId == null) {
            return false;
        }
        List<UUID> accessibleDeptIds = getAccessibleDeptIds();
        return accessibleDeptIds.contains(deptId);
    }

    /**
     * 更新当前用户的权限信息（写 Sa-Token 会话）。
     *
     * <p>API Key 请求（快照为 API Key 身份）禁止调用：不建 Sa-Token 会话，写会话只会写到一个
     * 不存在的登录态上，直接忽略并记录告警。</p>
     *
     * @param loginAccount 更新后的登录账户信息
     */
    public static void updateLoginAccount(LoginAccount loginAccount) {
        if (isApiKeyRequest()) {
            org.slf4j.LoggerFactory.getLogger(SaTokenUtils.class)
                    .warn("[API Key] updateLoginAccount 对 API Key 请求禁止调用，已忽略");
            return;
        }
        if (StpUtil.isLogin() && loginAccount != null) {
            StpUtil.getSession().set(Constants.LOGIN_USER_KEY, loginAccount);
        }
    }

    /**
     * 清除当前用户的权限缓存（写 Sa-Token 会话：退出登录）。
     *
     * <p>API Key 请求禁止调用（无 Sa-Token 会话）：直接忽略并记录告警。</p>
     */
    public static void clearPermissionCache() {
        if (isApiKeyRequest()) {
            org.slf4j.LoggerFactory.getLogger(SaTokenUtils.class)
                    .warn("[API Key] clearPermissionCache 对 API Key 请求禁止调用，已忽略");
            return;
        }
        if (StpUtil.isLogin()) {
            // 退出登录，彻底销毁会话；仅删除 LoginAccount 会留下"已登录但无权限上下文"的会话，
            // 数据在方言层会被 fail-closed 拦截，业务接口则可能因缺少 account 抛异常。
            StpUtil.logout();
        }
    }

    /**
     * 当前是否处于已认证身份（快照优先）：快照存在时以快照的 loggedIn 为准，不调用 StpUtil
     * （API Key 请求不建 Sa-Token 会话）；无快照回退 {@code StpUtil.isLogin()}。
     *
     * <p>内部守卫统一走本方法：快照已 bind 时不得再读 Sa-Token 登录态（否则 API Key 请求
     * 会被判为「未登录」而 return false）。</p>
     */
    private static boolean isAuthenticated() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null) {
            return snapshot.loggedIn();
        }
        return StpUtil.isLogin();
    }

    /** 当前请求是否为 API Key 认证身份（快照存在且 apiKey=true）。 */
    private static boolean isApiKeyRequest() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        return snapshot != null && snapshot.apiKey();
    }
}
