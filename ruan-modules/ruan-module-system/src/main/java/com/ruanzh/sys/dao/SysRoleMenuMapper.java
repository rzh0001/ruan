package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysRoleMenu;

/**
 * 角色菜单关联表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {

}
