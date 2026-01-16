package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import java.util.List;

/**
 * 菜单表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysMenuService extends BaseService<SysMenu> {

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    List<SysMenuTreeVO> getTree();

}