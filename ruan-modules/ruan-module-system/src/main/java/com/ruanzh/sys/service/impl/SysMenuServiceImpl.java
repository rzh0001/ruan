package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.dao.MenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import org.springframework.stereotype.Service;

/**
 * 系统菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysMenuServiceImpl extends ServiceImpl<MenuMapper, SysMenu>  implements SysMenuService {

}
