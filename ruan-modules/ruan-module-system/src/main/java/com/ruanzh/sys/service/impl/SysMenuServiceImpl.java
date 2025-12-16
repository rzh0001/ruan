package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.dao.MenuMapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.sys.enums.MenuTypeEnum;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 系统菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl extends ServiceImpl<MenuMapper, SysMenu> implements SysMenuService {

    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;

    @Override
    public List<SysMenu> getUserMenuTree(Long userId) {
        List<SysMenu> userMenus = sysMenuMapper.selectMenusByAccountId(userId);
        return buildMenuTree(userMenus);
    }

    @Override
    public List<SysMenu> getAllMenuTree() {
        List<SysMenu> allMenus = sysMenuMapper.selectAllMenusOrderBySort();
        return buildMenuTree(allMenus);
    }

    @Override
    public List<SysMenu> getChildrenByParentId(Long parentId) {
        return sysMenuMapper.selectChildrenByParentId(parentId);
    }

    @Override
    public List<String> getUserPermissions(Long userId) {
        return sysMenuMapper.selectPermissionsByAccountId(userId);
    }

    @Override
    public boolean hasMenuPermission(Long userId, String menuCode) {
        List<String> permissions = getUserPermissions(userId);
        return permissions.contains(menuCode);
    }

    @Override
    public void refreshUserMenuCache(Long userId) {
        // TODO: 实现用户菜单缓存刷新逻辑
        // 可以通过Redis或其他缓存机制实现
        clearUserMenuCache(userId);
    }

    @Override
    public boolean canDelete(Long menuId) {
        // 检查是否有子菜单
        int childCount = sysMenuMapper.countChildrenByMenuId(menuId);
        if (childCount > 0) {
            return false;
        }

        // 检查是否有角色使用该菜单
        int roleCount = sysRoleMenuMapper.countRolesByMenuId(menuId);
        return roleCount == 0;
    }

    @Override
    @Transactional
    public void deleteMenuSafely(Long menuId) {
        if (!canDelete(menuId)) {
            throw new BusinessException("菜单下存在子菜单或被角色使用，无法删除");
        }

        removeById(menuId);
    }

    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        if (menus == null || menus.isEmpty()) {
            return new ArrayList<>();
        }

        // 按父菜单ID分组
        Map<Long, List<SysMenu>> menuMap = menus.stream()
                .collect(Collectors.groupingBy(menu -> 
                    menu.getParentId() == null ? 0L : menu.getParentId()));

        return buildMenuTreeRecursive(menuMap, 0L);
    }

    @Override
    public String getMenuPath(Long menuId) {
        SysMenu menu = getById(menuId);
        if (menu == null) {
            return "";
        }

        StringBuilder path = new StringBuilder();
        buildMenuPath(menu, path);
        return path.toString();
    }

    /**
     * 递归构建菜单树
     *
     * @param menuMap 菜单分组Map
     * @param parentId 父菜单ID
     * @return 菜单树列表
     */
    private List<SysMenu> buildMenuTreeRecursive(Map<Long, List<SysMenu>> menuMap, Long parentId) {
        List<SysMenu> result = new ArrayList<>();
        List<SysMenu> children = menuMap.get(parentId);
        
        if (children != null) {
            for (SysMenu menu : children) {
                // 递归构建子菜单
                List<SysMenu> subChildren = buildMenuTreeRecursive(menuMap, menu.getId());
                // TODO: 使用VO类处理树形结构，暂时注释
                // menu.setChildren(subChildren);
                result.add(menu);
            }
        }

        return result;
    }

    /**
     * 构建菜单路径
     *
     * @param menu 菜单
     * @param path 路径构建器
     */
    private void buildMenuPath(SysMenu menu, StringBuilder path) {
        if (menu.getParentId() != null && menu.getParentId() != 0) {
            SysMenu parent = getById(menu.getParentId());
            if (parent != null) {
                buildMenuPath(parent, path);
                path.append(" > ");
            }
        }
        path.append(menu.getMenuName());
    }

    /**
     * 清除用户菜单缓存
     *
     * @param userId 用户ID
     */
    private void clearUserMenuCache(Long userId) {
        // TODO: 实现用户菜单缓存清除逻辑
        // 例如：redisTemplate.delete("user:menus:" + userId);
    }
}
