package com.ruanzh.sys.service;

import com.ruanzh.service.BaseService;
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
     * 获取用户的权限代码列表
     *
     * @param userId 用户ID
     * @return 权限代码列表
     */
    List<String> getUserPermissions(Long userId);

    /**
     * 获取用户的菜单树
     *
     * @param userId 用户ID
     * @return 菜单树列表
     */
    List<SysMenu> getUserMenuTree(Long userId);

    /**
     * 刷新用户菜单缓存
     *
     * @param userId 用户ID
     */
    void refreshUserMenuCache(Long userId);

    /**
     * 获取菜单树形结构
     *
     * @return 菜单树形结构
     */
    List<SysMenuTreeVO> getMenuTree();
}
