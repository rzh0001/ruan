package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysMenu;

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
     * 根据账户ID查询账户所有角色的菜单权限
     * 
     * @param accountId 账户ID
     * @return 菜单列表
     */
    @Select("SELECT DISTINCT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id AND rm.deleted = 0 " +
            "INNER JOIN sys_role r ON rm.role_id = r.id AND r.deleted = 0 AND r.scope = 'system' " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id AND ar.deleted = 0 " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND m.status = 1 AND m.deleted = 0 " +
            "ORDER BY m.sort_order ASC")
    List<SysMenu> selectAccountMenus(@Param("accountId") UUID accountId);

    /**
     * 根据账户ID查询账户的数据权限范围
     * 返回账户所有角色中权限范围最大的那个
     * 
     * @param accountId 账户ID
     * @return 最大数据权限范围值
     */
    @Select("SELECT MIN(r.data_scope) FROM sys_role r " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id AND ar.deleted = 0 " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND r.deleted = 0 AND r.scope = 'system'")
    Integer selectAccountMaxDataScope(@Param("accountId") UUID accountId);

    /**
     * 根据账户ID查询角色列表
     *
     * @param accountId 账户ID
     * @return 角色列表
     */
    @Select("SELECT r.* FROM sys_role r " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id AND ar.deleted = 0 " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND r.deleted = 0 AND r.scope = 'system'")
    List<SysRole> selectRolesByAccountId(@Param("accountId") UUID accountId);

}
