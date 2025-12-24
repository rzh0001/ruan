package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;

/**
 * 菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl  implements SysMenuService{

    private final SysMenuMapper sysMenuMapper;

    @Override
    public BaseMapper<SysMenu> getMapper() {
        return sysMenuMapper;
    }

    @Override
    public Class<SysMenu> getEntityClass() {
        return SysMenu.class;
    }

}
