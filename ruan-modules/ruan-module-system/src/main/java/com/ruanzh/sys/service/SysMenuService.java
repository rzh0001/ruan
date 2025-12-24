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
     * 获取菜单树形结构
     * 
     * @return 菜单树形结构列表
     */
    List<SysMenuTreeVO> getMenuTree();

    /**
     * 根据账户ID获取菜单树形结构
     * 
     * @param accountId 账户ID
     * @return 菜单树形结构列表
     */
    List<SysMenuTreeVO> getMenuTreeByAccountId(Long accountId);

    /**
     * 根据账户ID获取用户权限列表
     * 
     * @param accountId 账户ID
     * @return 权限标识列表
     */
    List<String> getUserPermissions(Long accountId);

    /**
     * 根据账户ID获取用户菜单树
     * 
     * @param accountId 账户ID
     * @return 菜单列表
     */
    List<SysMenu> getUserMenuTree(Long accountId);

    /**
     * 刷新用户菜单缓存
     * 
     * @param accountId 账户ID
     */
    void refreshUserMenuCache(Long accountId);

    /**
     * 构建菜单树形结构
     * 
     * @param menuList 菜单列表
     * @return 菜单树形结构列表
     */
    List<SysMenuTreeVO> buildMenuTree(List<SysMenu> menuList);

    /**
     * 将菜单实体转换为树形VO
     * 
     * @param menu 菜单实体
     * @return 菜单树形VO
     */
    SysMenuTreeVO convertToTreeVO(SysMenu menu);
}
