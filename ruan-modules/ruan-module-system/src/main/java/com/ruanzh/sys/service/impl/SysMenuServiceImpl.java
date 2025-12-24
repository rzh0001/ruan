package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl implements SysMenuService {

    private final SysMenuMapper sysMenuMapper;

    @Override
    public BaseMapper<SysMenu> getMapper() {
        return sysMenuMapper;
    }

    @Override
    public Class<SysMenu> getEntityClass() {
        return SysMenu.class;
    }

    @Override
    public List<SysMenuTreeVO> getMenuTree() {
        // 查询所有启用的菜单，按层级和排序字段排序
        List<SysMenu> allMenus = sysMenuMapper.selectAllOrderByLevel();
        return buildMenuTree(allMenus);
    }

    @Override
    public List<SysMenuTreeVO> getMenuTreeByAccountId(Long accountId) {
        // 查询用户有权限的菜单
        List<SysMenu> userMenus = sysMenuMapper.selectAccountMenuTree(accountId);
        return buildMenuTree(userMenus);
    }

    @Override
    public List<String> getUserPermissions(Long accountId) {
        return sysMenuMapper.selectPermissionsByAccountId(accountId);
    }

    @Override
    public List<SysMenu> getUserMenuTree(Long accountId) {
        return sysMenuMapper.selectMenusByAccountId(accountId);
    }

    @Override
    public void refreshUserMenuCache(Long accountId) {
        // TODO: 实现缓存刷新逻辑
        // 这里可以清除Redis缓存或其他缓存机制
    }

    @Override
    public List<SysMenuTreeVO> buildMenuTree(List<SysMenu> menuList) {
        if (menuList == null || menuList.isEmpty()) {
            return new ArrayList<>();
        }

        // 转换为TreeVO
        List<SysMenuTreeVO> treeVOList = menuList.stream()
                .map(this::convertToTreeVO)
                .collect(Collectors.toList());

        // 按parentId分组
        Map<Long, List<SysMenuTreeVO>> menuMap = treeVOList.stream()
                .collect(Collectors.groupingBy(menu -> menu.getParentId() == null ? 0L : menu.getParentId()));

        // 构建树形结构
        List<SysMenuTreeVO> rootMenus = menuMap.getOrDefault(0L, new ArrayList<>());
        
        // 递归设置子菜单
        setChildren(rootMenus, menuMap);
        
        return rootMenus;
    }

    /**
     * 递归设置子菜单
     * 
     * @param parentMenus 父菜单列表
     * @param menuMap 菜单映射表
     */
    private void setChildren(List<SysMenuTreeVO> parentMenus, Map<Long, List<SysMenuTreeVO>> menuMap) {
        for (SysMenuTreeVO parent : parentMenus) {
            List<SysMenuTreeVO> children = menuMap.get(parent.getId());
            if (children != null && !children.isEmpty()) {
                parent.setChildren(children);
                // 递归设置子菜单的子菜单
                setChildren(children, menuMap);
            }
        }
    }

    @Override
    public SysMenuTreeVO convertToTreeVO(SysMenu menu) {
        if (menu == null) {
            return null;
        }

        SysMenuTreeVO treeVO = new SysMenuTreeVO();
        treeVO.setId(menu.getId());
        treeVO.setMenuName(menu.getMenuName());
        treeVO.setMenuCode(menu.getMenuCode());
        treeVO.setParentId(menu.getParentId());
        treeVO.setMenuType(menu.getMenuType());
        treeVO.setPath(menu.getPath());
        treeVO.setComponent(menu.getComponent());
        treeVO.setIcon(menu.getIcon());
        treeVO.setTitle(menu.getTitle());
        treeVO.setIsHidden(menu.getIsHidden());
        treeVO.setIsCache(menu.getIsCache());
        treeVO.setIsAffix(menu.getIsAffix());
        treeVO.setPermissionCode(menu.getPermissionCode());
        treeVO.setSortOrder(menu.getSortOrder());
        treeVO.setStatus(menu.getStatus());
        
        return treeVO;
    }
}
