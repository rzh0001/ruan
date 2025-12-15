package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.service.SysRoleMenuService;
import org.springframework.stereotype.Service;

/**
 * 角色菜单关联表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysRoleMenuServiceImpl extends ServiceImpl<SysRoleMenuMapper, SysRoleMenu>  implements SysRoleMenuService{

}
