package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysMenu;

import java.util.List;

/**
 * 系统菜单表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysMenuService extends IService<SysMenu> {

    /**
     * 获取用户菜单树
     *
     * @param userId 用户ID
     * @return 菜单树列表
     */
    List<SysMenu> getUserMenuTree(Long userId);

    /**
     * 获取所有菜单树
     *
     * @return 菜单树列表
     */
    List<SysMenu> getAllMenuTree();

    /**
     * 根据父菜单ID获取子菜单列表
     *
     * @param parentId 父菜单ID
     * @return 子菜单列表
     */
    List<SysMenu> getChildrenByParentId(Long parentId);

    /**
     * 获取用户权限标识列表
     *
     * @param userId 用户ID
     * @return 权限标识列表
     */
    List<String> getUserPermissions(Long userId);

    /**
     * 检查用户是否有菜单权限
     *
     * @param userId 用户ID
     * @param menuCode 菜单编码
     * @return 是否有权限
     */
    boolean hasMenuPermission(Long userId, String menuCode);

    /**
     * 刷新用户菜单缓存
     *
     * @param userId 用户ID
     */
    void refreshUserMenuCache(Long userId);

    /**
     * 验证菜单是否可以删除
     *
     * @param menuId 菜单ID
     * @return 是否可以删除
     */
    boolean canDelete(Long menuId);

    /**
     * 删除菜单（包含安全检查）
     *
     * @param menuId 菜单ID
     */
    void deleteMenuSafely(Long menuId);

    /**
     * 构建菜单树形结构
     *
     * @param menus 菜单列表
     * @return 菜单树列表
     */
    List<SysMenu> buildMenuTree(List<SysMenu> menus);

    /**
     * 获取菜单路径
     *
     * @param menuId 菜单ID
     * @return 菜单路径
     */
    String getMenuPath(Long menuId);
}
