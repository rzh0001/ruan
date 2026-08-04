package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysRoleMenu;

import java.util.List;

/**
 * 角色菜单关联表 映射层
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {

    /**
     * 根据菜单ID统计关联的角色数量
     *
     * @param menuId 菜单ID
     * @return 角色数量
     */
    @Select("SELECT COUNT(*) FROM sys_role_menu WHERE menu_id = #{menuId}")
    int countRolesByMenuId(@Param("menuId") UUID menuId);

    /**
     * 根据角色ID删除角色菜单关联
     *
     * @param roleId 角色ID
     * @return 删除数量
     */
    @Delete("DELETE FROM sys_role_menu WHERE role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据角色ID查询菜单ID列表
     *
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    @Select("SELECT menu_id FROM sys_role_menu WHERE role_id = #{roleId}")
    List<UUID> selectMenuIdsByRoleId(@Param("roleId") UUID roleId);
}
