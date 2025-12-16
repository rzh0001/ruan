package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysMenu;
import java.util.List;

/**
 * 系统菜单表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 查询所有菜单，按层级和排序字段排序
     * 
     * @return 菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE status = 1 ORDER BY parent_id ASC, sort_order ASC")
    List<SysMenu> selectAllOrderByLevel();

    /**
     * 根据父菜单ID查询子菜单列表
     * 
     * @param parentId 父菜单ID
     * @return 子菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE parent_id = #{parentId} AND status = 1 ORDER BY sort_order ASC")
    List<SysMenu> selectChildrenByParentId(@Param("parentId") Long parentId);

    /**
     * 根据菜单类型查询菜单列表
     * 
     * @param menuType 菜单类型：1目录，2菜单，3按钮
     * @return 菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE menu_type = #{menuType} AND status = 1 ORDER BY sort_order ASC")
    List<SysMenu> selectByMenuType(@Param("menuType") Integer menuType);

    /**
     * 根据账户ID查询账户有权限的菜单树
     * 
     * @param accountId 账户ID
     * @return 菜单列表
     */
    @Select("SELECT DISTINCT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_role r ON rm.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND m.status = 1 " +
            "ORDER BY m.parent_id ASC, m.sort_order ASC")
    List<SysMenu> selectAccountMenuTree(@Param("accountId") Long accountId);

    /**
     * 根据账户ID查询账户的权限标识列表
     * 
     * @param accountId 账户ID
     * @return 权限标识列表
     */
    @Select("SELECT DISTINCT m.permission_code FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_role r ON rm.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND m.status = 1 " +
            "AND m.permission_code IS NOT NULL AND m.permission_code != ''")
    List<String> selectAccountPermissionCodes(@Param("accountId") Long accountId);

    /**
     * 根据角色ID查询角色关联的菜单ID列表
     * 
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    @Select("SELECT rm.menu_id FROM sys_role_menu rm " +
            "INNER JOIN sys_menu m ON rm.menu_id = m.id " +
            "WHERE rm.role_id = #{roleId} AND m.status = 1")
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 根据菜单编码查询菜单
     * 
     * @param menuCode 菜单编码
     * @return 菜单信息
     */
    @Select("SELECT * FROM sys_menu WHERE menu_code = #{menuCode} AND status = 1")
    SysMenu selectByMenuCode(@Param("menuCode") String menuCode);

    /**
     * 根据权限标识查询菜单
     * 
     * @param permissionCode 权限标识
     * @return 菜单信息
     */
    @Select("SELECT * FROM sys_menu WHERE permission_code = #{permissionCode} AND status = 1")
    SysMenu selectByPermissionCode(@Param("permissionCode") String permissionCode);

    /**
     * 检查菜单下是否有子菜单
     * 
     * @param menuId 菜单ID
     * @return 子菜单数量
     */
    @Select("SELECT COUNT(*) FROM sys_menu WHERE parent_id = #{menuId} AND status = 1")
    int countChildrenByMenuId(@Param("menuId") Long menuId);

    /**
     * 查询顶级菜单列表
     * 
     * @return 顶级菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE (parent_id = 0 OR parent_id IS NULL) AND status = 1 ORDER BY sort_order ASC")
    List<SysMenu> selectTopLevelMenus();

    /**
     * 根据路径查询菜单
     * 
     * @param path 路由路径
     * @return 菜单信息
     */
    @Select("SELECT * FROM sys_menu WHERE path = #{path} AND status = 1")
    SysMenu selectByPath(@Param("path") String path);

    /**
     * 根据账户ID查询菜单列表
     *
     * @param accountId 账户ID
     * @return 菜单列表
     */
    @Select("SELECT DISTINCT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_role r ON rm.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND m.status = 1 " +
            "ORDER BY m.parent_id ASC, m.sort_order ASC")
    List<SysMenu> selectMenusByAccountId(@Param("accountId") Long accountId);

    /**
     * 查询所有菜单按排序字段排序
     *
     * @return 菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE status = 1 ORDER BY sort_order ASC")
    List<SysMenu> selectAllMenusOrderBySort();

    /**
     * 根据账户ID查询权限列表
     *
     * @param accountId 账户ID
     * @return 权限列表
     */
    @Select("SELECT DISTINCT m.permission_code FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_role r ON rm.role_id = r.id " +
            "INNER JOIN sys_account_role ar ON r.id = ar.role_id " +
            "WHERE ar.account_id = #{accountId} AND r.status = 1 AND m.status = 1 " +
            "AND m.permission_code IS NOT NULL AND m.permission_code != ''")
    List<String> selectPermissionsByAccountId(@Param("accountId") Long accountId);

}
