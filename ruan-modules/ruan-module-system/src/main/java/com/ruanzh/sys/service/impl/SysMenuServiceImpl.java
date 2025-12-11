package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.Menu;
import com.ruanzh.sys.dao.MenuMapper;
import com.ruanzh.sys.service.MenuService;
import org.springframework.stereotype.Service;

/**
 * 系统菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class MenuServiceImpl extends ServiceImpl<MenuMapper, Menu>  implements MenuService{

}
