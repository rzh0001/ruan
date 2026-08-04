package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.entity.SysAccount;

/**
 * 权限加载服务接口
 * 负责加载用户完整的权限信息
 *
 * @author ruanzh
 * @since 1.0
 */
public interface PermissionLoadService {

    /**
     * 根据用户账户信息构建完整的登录账户信息（包含权限）
     *
     * @param sysAccount 系统用户账户
     * @return 完整的登录账户信息
     */
    LoginAccount buildLoginAccount(SysAccount sysAccount);

    /**
     * 重新加载用户权限信息
     *
     * @param userId 用户ID
     * @return 更新后的登录账户信息
     */
    LoginAccount reloadUserPermissions(UUID userId);

    /**
     * 加载用户角色信息
     *
     * @param userId 用户ID
     * @return 角色编码列表
     */
    java.util.List<String> loadUserRoles(UUID userId);

    /**
     * 加载用户权限信息
     *
     * @param userId 用户ID
     * @return 权限标识集合
     */
    java.util.Set<String> loadUserPermissions(UUID userId);

    /**
     * 加载用户管辖部门ID列表
     *
     * @param userId 用户ID
     * @return 部门ID列表
     */
    java.util.List<UUID> loadUserManagedDeptIds(UUID userId);

    /**
     * 加载用户菜单信息
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    java.util.List<Object> loadUserMenus(UUID userId);

    /**
     * 清除用户权限缓存
     *
     * @param userId 用户ID
     */
    void clearUserPermissionCache(UUID userId);

    /**
     * 批量清除用户权限缓存
     *
     * @param userIds 用户ID列表
     */
    void clearUsersPermissionCache(java.util.List<UUID> userIds);
}