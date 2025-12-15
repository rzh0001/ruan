package com.ruanzh.util;

import com.ruanzh.common.LoginAccount;
// Removed direct enum dependency to avoid circular dependencies

import java.util.List;
import java.util.Set;

/**
 * PermissionUtils - 权限验证工具类
 * 提供权限检查和验证的便捷方法
 *
 * @author ruanzh
 * @since 1.0
 */
public class PermissionUtils {

    /**
     * 检查用户是否有指定权限
     *
     * @param loginAccount 登录用户信息
     * @param permission 权限标识
     * @return 是否有权限
     */
    public static boolean hasPermission(LoginAccount loginAccount, String permission) {
        if (loginAccount == null || permission == null || loginAccount.getPermissions() == null) {
            return false;
        }
        return loginAccount.getPermissions().contains(permission);
    }

    /**
     * 检查用户是否有任一权限
     *
     * @param loginAccount 登录用户信息
     * @param permissions 权限标识数组
     * @return 是否有权限
     */
    public static boolean hasAnyPermission(LoginAccount loginAccount, String... permissions) {
        if (loginAccount == null || permissions == null || permissions.length == 0 
            || loginAccount.getPermissions() == null) {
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
     * 检查用户是否有指定角色
     *
     * @param loginAccount 登录用户信息
     * @param role 角色标识
     * @return 是否有角色
     */
    public static boolean hasRole(LoginAccount loginAccount, String role) {
        if (loginAccount == null || role == null || loginAccount.getRoles() == null) {
            return false;
        }
        return loginAccount.getRoles().contains(role);
    }

    /**
     * 检查用户是否有任一角色
     *
     * @param loginAccount 登录用户信息
     * @param roles 角色标识数组
     * @return 是否有角色
     */
    public static boolean hasAnyRole(LoginAccount loginAccount, String... roles) {
        if (loginAccount == null || roles == null || roles.length == 0 
            || loginAccount.getRoles() == null) {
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
     * 检查用户是否可以访问指定数据类型和ID的数据
     *
     * @param loginAccount 登录用户信息
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 是否可以访问
     */
    public static boolean canAccessData(LoginAccount loginAccount, String dataType, Long dataId) {
        if (loginAccount == null || dataType == null || dataId == null) {
            return false;
        }

        // 根据数据权限范围判断 (使用常量值避免循环依赖)
        Integer dataScope = loginAccount.getDataScope();
        if (dataScope == null) {
            return false;
        }

        switch (dataScope) {
            case 1: // ALL - 全部数据权限
                return true;
            case 2: // DEPT_AND_CHILD - 本部门及下级部门
            case 3: // DEPT_ONLY - 本部门数据权限
                // 部门数据权限 - 需要具体业务逻辑判断
                return loginAccount.getManagedDeptIds() != null && 
                       !loginAccount.getManagedDeptIds().isEmpty();
            case 4: // SELF_ONLY - 仅本人数据权限
                // 仅本人数据权限 - 需要具体业务逻辑判断数据是否属于当前用户
                return false; // 默认返回false，由具体业务逻辑处理
            case 5: // CUSTOM - 自定义数据权限
                // 自定义数据权限 - 需要查询数据权限分配表
                return false; // 默认返回false，由具体业务逻辑处理
            default:
                return false;
        }
    }

    /**
     * 获取用户可访问的部门ID列表
     *
     * @param loginAccount 登录用户信息
     * @return 部门ID列表
     */
    public static List<Long> getAccessibleDeptIds(LoginAccount loginAccount) {
        if (loginAccount == null || loginAccount.getManagedDeptIds() == null) {
            return List.of();
        }
        return loginAccount.getManagedDeptIds();
    }

    /**
     * 检查用户是否为部门主管
     *
     * @param loginAccount 登录用户信息
     * @return 是否为部门主管
     */
    public static boolean isDeptLeader(LoginAccount loginAccount) {
        return loginAccount != null && Boolean.TRUE.equals(loginAccount.getIsDeptLeader());
    }

    /**
     * 检查用户是否可以访问指定部门的数据
     *
     * @param loginAccount 登录用户信息
     * @param deptId 部门ID
     * @return 是否可以访问
     */
    public static boolean canAccessDept(LoginAccount loginAccount, Long deptId) {
        if (loginAccount == null || deptId == null) {
            return false;
        }

        Integer dataScope = loginAccount.getDataScope();
        if (dataScope == null) {
            return false;
        }

        switch (dataScope) {
            case 1: // ALL - 全部数据权限
                return true;
            case 2: // DEPT_AND_CHILD - 本部门及下级部门
            case 3: // DEPT_ONLY - 本部门数据权限
                List<Long> accessibleDeptIds = getAccessibleDeptIds(loginAccount);
                return accessibleDeptIds.contains(deptId);
            case 4: // SELF_ONLY - 仅本人数据权限，只能访问自己所属部门
                return deptId.equals(loginAccount.getDeptId());
            default:
                return false;
        }
    }

    /**
     * 检查用户是否有超级管理员权限
     *
     * @param loginAccount 登录用户信息
     * @return 是否为超级管理员
     */
    public static boolean isSuperAdmin(LoginAccount loginAccount) {
        if (loginAccount == null) {
            return false;
        }
        Integer dataScope = loginAccount.getDataScope();
        return Integer.valueOf(1).equals(dataScope); // 1 = ALL (全部数据权限)
    }

    /**
     * 验证权限标识格式是否正确
     *
     * @param permission 权限标识
     * @return 是否格式正确
     */
    public static boolean isValidPermission(String permission) {
        if (permission == null || permission.trim().isEmpty()) {
            return false;
        }
        // 权限标识格式：模块:操作 (例如: user:create, dept:view)
        return permission.matches("^[a-zA-Z0-9_]+:[a-zA-Z0-9_]+$");
    }

    /**
     * 验证角色编码格式是否正确
     *
     * @param roleCode 角色编码
     * @return 是否格式正确
     */
    public static boolean isValidRoleCode(String roleCode) {
        if (roleCode == null || roleCode.trim().isEmpty()) {
            return false;
        }
        // 角色编码格式：ROLE_XXX (例如: ROLE_ADMIN, ROLE_USER)
        return roleCode.matches("^ROLE_[A-Z0-9_]+$");
    }

    /**
     * 合并多个用户的权限集合
     *
     * @param permissionSets 权限集合列表
     * @return 合并后的权限集合
     */
    @SafeVarargs
    public static Set<String> mergePermissions(Set<String>... permissionSets) {
        Set<String> mergedPermissions = new java.util.HashSet<>();
        if (permissionSets != null) {
            for (Set<String> permissions : permissionSets) {
                if (permissions != null) {
                    mergedPermissions.addAll(permissions);
                }
            }
        }
        return mergedPermissions;
    }

    /**
     * 合并多个用户的角色列表
     *
     * @param roleLists 角色列表数组
     * @return 合并后的角色列表
     */
    @SafeVarargs
    public static List<String> mergeRoles(List<String>... roleLists) {
        Set<String> mergedRoles = new java.util.HashSet<>();
        if (roleLists != null) {
            for (List<String> roles : roleLists) {
                if (roles != null) {
                    mergedRoles.addAll(roles);
                }
            }
        }
        return new java.util.ArrayList<>(mergedRoles);
    }
}