package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysPermission;

import java.util.List;

/**
 * 权限表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 根据账户ID查询权限列表
     *
     * @param accountId 账户ID
     * @return 权限列表
     */
    @Select("SELECT DISTINCT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id AND rp.deleted = 0 " +
            "INNER JOIN sys_role r ON rp.role_id = r.id AND r.deleted = 0 AND r.scope = 'system' " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id AND ar.deleted = 0 " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1 AND p.deleted = 0")
    List<SysPermission> selectPermissionsByAccountId(@Param("accountId") UUID accountId);

    /**
     * 根据角色ID查询权限列表
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    @Select("SELECT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id AND rp.deleted = 0 " +
            "WHERE rp.role_id = #{roleId} AND p.status = 1 AND p.deleted = 0")
    List<SysPermission> selectPermissionsByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据账户ID查询权限编码列表
     *
     * @param accountId 账户ID
     * @return 权限编码列表
     */
    @Select("SELECT DISTINCT p.permission_code FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id AND rp.deleted = 0 " +
            "INNER JOIN sys_role r ON rp.role_id = r.id AND r.deleted = 0 AND r.scope = 'system' " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id AND ar.deleted = 0 " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1 AND p.deleted = 0 " +
            "AND p.permission_code IS NOT NULL AND p.permission_code != ''")
    List<String> selectPermissionCodesByAccountId(@Param("accountId") UUID accountId);

}
