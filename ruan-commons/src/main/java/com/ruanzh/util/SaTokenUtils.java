package com.ruanzh.util;
import java.util.UUID;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.SaTokenContextException;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;

import java.util.List;
import java.util.Set;

/**
 * SaTokenUtils - 扩展Sa-Token工具类，增加权限相关方法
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
     * 获取当前登录用户ID（UUID）。未登录或无法获取上下文时返回 null。
     */
    public static UUID getLoginIdAsUuid() {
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

    public static LoginAccount getLoginAccount() {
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
        if (!StpUtil.isLogin()) {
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
        if (!StpUtil.isLogin() || permissions == null || permissions.length == 0) {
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
        if (!StpUtil.isLogin()) {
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
        if (!StpUtil.isLogin() || roles == null || roles.length == 0) {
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
        if (!StpUtil.isLogin()) {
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
        if (!StpUtil.isLogin()) {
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
        if (!StpUtil.isLogin()) {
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
        if (!StpUtil.isLogin()) {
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
        if (!StpUtil.isLogin() || deptId == null) {
            return false;
        }
        List<UUID> accessibleDeptIds = getAccessibleDeptIds();
        return accessibleDeptIds.contains(deptId);
    }

    /**
     * 更新当前用户的权限信息
     *
     * @param loginAccount 更新后的登录账户信息
     */
    public static void updateLoginAccount(LoginAccount loginAccount) {
        if (StpUtil.isLogin() && loginAccount != null) {
            StpUtil.getSession().set(Constants.LOGIN_USER_KEY, loginAccount);
        }
    }

    /**
     * 清除当前用户的权限缓存
     */
    public static void clearPermissionCache() {
        if (StpUtil.isLogin()) {
            // 退出登录，彻底销毁会话；仅删除 LoginAccount 会留下"已登录但无权限上下文"的会话，
            // 数据在方言层会被 fail-closed 拦截，业务接口则可能因缺少 account 抛异常。
            StpUtil.logout();
        }
    }
}
