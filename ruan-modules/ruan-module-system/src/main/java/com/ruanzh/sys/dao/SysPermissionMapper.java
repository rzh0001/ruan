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
     * 根据权限类型查询权限列表
     * 
     * @param permissionType 权限类型：1菜单权限，2按钮权限，3接口权限
     * @return 权限列表
     */
    @Select("SELECT * FROM sys_permission WHERE permission_type = #{permissionType} AND status = 1 ORDER BY sort_order ASC")
    List<SysPermission> selectByPermissionType(@Param("permissionType") Integer permissionType);

    /**
     * 根据权限编码查询权限
     * 
     * @param permissionCode 权限编码
     * @return 权限信息
     */
    @Select("SELECT * FROM sys_permission WHERE permission_code = #{permissionCode} AND status = 1")
    SysPermission selectByPermissionCode(@Param("permissionCode") String permissionCode);

    /**
     * 根据资源URL和请求方法查询权限
     * 
     * @param resourceUrl 资源URL
     * @param requestMethod 请求方法
     * @return 权限列表
     */
    @Select("SELECT * FROM sys_permission WHERE resource_url = #{resourceUrl} " +
            "AND (request_method = #{requestMethod} OR request_method IS NULL OR request_method = '') " +
            "AND status = 1")
    List<SysPermission> selectByUrlAndMethod(@Param("resourceUrl") String resourceUrl, @Param("requestMethod") String requestMethod);

    /**
     * 根据URL模式匹配查询权限（支持通配符）
     * 
     * @param resourceUrl 资源URL
     * @param requestMethod 请求方法
     * @return 权限列表
     */
    List<SysPermission> selectByUrlPattern(@Param("resourceUrl") String resourceUrl, @Param("requestMethod") String requestMethod);

    /**
     * 根据账户ID查询账户所有接口权限
     * 
     * @param accountId 账户ID
     * @return 权限列表
     */
    @Select("SELECT DISTINCT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "INNER JOIN sys_role r ON rp.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1 " +
            "AND p.permission_type = 3")
    List<SysPermission> selectAccountApiPermissions(@Param("accountId") UUID accountId);

    /**
     * 根据角色ID查询角色关联的权限ID列表
     * 
     * @param roleId 角色ID
     * @return 权限ID列表
     */
    @Select("SELECT rp.permission_id FROM sys_role_permission rp " +
            "INNER JOIN sys_permission p ON rp.permission_id = p.id " +
            "WHERE rp.role_id = #{roleId} AND p.status = 1")
    List<UUID> selectPermissionIdsByRoleId(@Param("roleId") UUID roleId);

    /**
     * 查询所有接口权限
     * 
     * @return 接口权限列表
     */
    @Select("SELECT * FROM sys_permission WHERE permission_type = 3 AND status = 1 ORDER BY sort_order ASC")
    List<SysPermission> selectAllApiPermissions();

    /**
     * 根据账户ID和URL检查账户是否有访问权限
     * 
     * @param accountId 账户ID
     * @param resourceUrl 资源URL
     * @param requestMethod 请求方法
     * @return 权限数量（大于0表示有权限）
     */
    @Select("SELECT COUNT(DISTINCT p.id) FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "INNER JOIN sys_role r ON rp.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1 " +
            "AND p.resource_url = #{resourceUrl} " +
            "AND (p.request_method = #{requestMethod} OR p.request_method IS NULL OR p.request_method = '')")
    int checkAccountPermission(@Param("accountId") UUID accountId, @Param("resourceUrl") String resourceUrl, @Param("requestMethod") String requestMethod);

    /**
     * 检查权限是否被角色使用
     * 
     * @param permissionId 权限ID
     * @return 使用该权限的角色数量
     */
    @Select("SELECT COUNT(*) FROM sys_role_permission WHERE permission_id = #{permissionId}")
    int countRolesByPermissionId(@Param("permissionId") UUID permissionId);

    /**
     * 根据账户ID查询权限列表
     *
     * @param accountId 账户ID
     * @return 权限列表
     */
    @Select("SELECT DISTINCT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "INNER JOIN sys_role r ON rp.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1")
    List<SysPermission> selectPermissionsByAccountId(@Param("accountId") UUID accountId);

    /**
     * 根据角色ID查询权限列表
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    @Select("SELECT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "WHERE rp.role_id = #{roleId} AND p.status = 1")
    List<SysPermission> selectPermissionsByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据账户ID查询权限编码列表
     *
     * @param accountId 账户ID
     * @return 权限编码列表
     */
    @Select("SELECT DISTINCT p.permission_code FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "INNER JOIN sys_role r ON rp.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND p.status = 1 " +
            "AND p.permission_code IS NOT NULL AND p.permission_code != ''")
    List<String> selectPermissionCodesByAccountId(@Param("accountId") UUID accountId);

}
