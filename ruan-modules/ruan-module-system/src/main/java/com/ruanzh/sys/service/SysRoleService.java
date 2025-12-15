package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.enums.DataScopeEnum;

import java.util.List;

/**
 * 角色表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysRoleService extends IService<SysRole> {

    /**
     * 根据用户ID获取角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRole> getRolesByUserId(Long userId);

    /**
     * 为角色分配菜单权限
     *
     * @param roleId 角色ID
     * @param menuIds 菜单ID列表
     */
    void assignMenuPermissions(Long roleId, List<Long> menuIds);

    /**
     * 为角色分配接口权限
     *
     * @param roleId 角色ID
     * @param permissionIds 权限ID列表
     */
    void assignApiPermissions(Long roleId, List<Long> permissionIds);

    /**
     * 获取角色的菜单权限ID列表
     *
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    List<Long> getRoleMenuIds(Long roleId);

    /**
     * 获取角色的接口权限ID列表
     *
     * @param roleId 角色ID
     * @return 权限ID列表
     */
    List<Long> getRolePermissionIds(Long roleId);

    /**
     * 设置角色数据权限范围
     *
     * @param roleId 角色ID
     * @param dataScope 数据权限范围
     */
    void setRoleDataScope(Long roleId, DataScopeEnum dataScope);

    /**
     * 获取用户的数据权限范围
     *
     * @param userId 用户ID
     * @return 数据权限范围
     */
    DataScopeEnum getUserDataScope(Long userId);

    /**
     * 验证角色是否可以删除
     *
     * @param roleId 角色ID
     * @return 是否可以删除
     */
    boolean canDelete(Long roleId);

    /**
     * 删除角色（包含安全检查）
     *
     * @param roleId 角色ID
     */
    void deleteRoleSafely(Long roleId);

    /**
     * 清除角色相关缓存
     *
     * @param roleId 角色ID
     */
    void clearRoleCache(Long roleId);
}
