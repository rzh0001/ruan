package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysPermission;
import java.util.List;

/**
 * 角色表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 根据账户ID查询账户角色列表
     * 
     * @param accountId 账户ID
     * @return 角色列表
     */
    @Select("SELECT r.* FROM sys_role r " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1")
    List<SysRole> selectByAccountId(@Param("accountId") UUID accountId);

    /**
     * 根据角色ID查询角色关联的菜单列表
     * 
     * @param roleId 角色ID
     * @return 菜单列表
     */
    @Select("SELECT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "WHERE rm.role_id = #{roleId} AND m.status = 1 " +
            "ORDER BY m.sort_order ASC")
    List<SysMenu> selectMenusByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据角色ID查询角色关联的权限列表
     * 
     * @param roleId 角色ID
     * @return 权限列表
     */
    @Select("SELECT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "WHERE rp.role_id = #{roleId} AND p.status = 1")
    List<SysPermission> selectPermissionsByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据账户ID查询账户所有角色的菜单权限
     * 
     * @param accountId 账户ID
     * @return 菜单列表
     */
    @Select("SELECT DISTINCT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_role r ON rm.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND m.status = 1 " +
            "ORDER BY m.sort_order ASC")
    List<SysMenu> selectAccountMenus(@Param("accountId") UUID accountId);

    /**
     * 根据账户ID查询账户所有角色的接口权限
     * 
     * @param accountId 账户ID
     * @return 权限列表
     */
    @Select("SELECT DISTINCT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "INNER JOIN sys_role r ON rp.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1")
    List<SysPermission> selectAccountPermissions(@Param("accountId") UUID accountId);

    /**
     * 根据账户ID查询账户的数据权限范围
     * 返回账户所有角色中权限范围最大的那个
     * 
     * @param accountId 账户ID
     * @return 最大数据权限范围值
     */
    @Select("SELECT MIN(r.data_scope) FROM sys_role r " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1")
    Integer selectAccountMaxDataScope(@Param("accountId") UUID accountId);

    /**
     * 根据角色编码查询角色
     * 
     * @param roleCode 角色编码
     * @return 角色信息
     */
    @Select("SELECT * FROM sys_role WHERE role_code = #{roleCode} AND status = 1")
    SysRole selectByRoleCode(@Param("roleCode") String roleCode);

    /**
     * 检查角色是否被用户使用
     * 
     * @param roleId 角色ID
     * @return 使用该角色的用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account_role WHERE role_id = #{roleId}")
    int countUsersByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据数据权限范围查询角色列表
     * 
     * @param dataScope 数据权限范围
     * @return 角色列表
     */
    @Select("SELECT * FROM sys_role WHERE data_scope = #{dataScope} AND status = 1 ORDER BY sort_order ASC")
    List<SysRole> selectByDataScope(@Param("dataScope") Integer dataScope);

    /**
     * 根据账户ID查询角色列表
     *
     * @param accountId 账户ID
     * @return 角色列表
     */
    @Select("SELECT r.* FROM sys_role r " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1")
    List<SysRole> selectRolesByAccountId(@Param("accountId") UUID accountId);

}
