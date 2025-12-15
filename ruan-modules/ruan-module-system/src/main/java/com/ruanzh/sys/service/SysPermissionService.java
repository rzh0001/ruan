package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysPermission;

import java.util.List;

/**
 * 权限表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysPermissionService extends IService<SysPermission> {

    /**
     * 根据用户ID获取权限列表
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    List<SysPermission> getPermissionsByUserId(Long userId);

    /**
     * 根据角色ID获取权限列表
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    List<SysPermission> getPermissionsByRoleId(Long roleId);

    /**
     * 检查用户是否有接口权限
     *
     * @param userId 用户ID
     * @param permissionCode 权限编码
     * @return 是否有权限
     */
    boolean hasPermission(Long userId, String permissionCode);

    /**
     * 检查用户是否有任一权限
     *
     * @param userId 用户ID
     * @param permissionCodes 权限编码列表
     * @return 是否有权限
     */
    boolean hasAnyPermission(Long userId, List<String> permissionCodes);

    /**
     * 获取用户所有权限编码
     *
     * @param userId 用户ID
     * @return 权限编码列表
     */
    List<String> getUserPermissionCodes(Long userId);

    /**
     * 根据权限类型获取权限列表
     *
     * @param permissionType 权限类型
     * @return 权限列表
     */
    List<SysPermission> getPermissionsByType(Integer permissionType);

    /**
     * 验证权限是否可以删除
     *
     * @param permissionId 权限ID
     * @return 是否可以删除
     */
    boolean canDelete(Long permissionId);

    /**
     * 删除权限（包含安全检查）
     *
     * @param permissionId 权限ID
     */
    void deletePermissionSafely(Long permissionId);

    /**
     * 刷新用户权限缓存
     *
     * @param userId 用户ID
     */
    void refreshUserPermissionCache(Long userId);
}
