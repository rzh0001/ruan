package com.ruanzh.sys.service.biz;
import java.util.UUID;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.service.SysMenuService;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU;

/**
 * 系统菜单业务服务
 * 处理复杂的菜单业务逻辑
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysMenuBizService {

    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMapper sysRoleMapper;

    /** 仅用于解析父菜单名称；使用字段注入以保持既有构造函数签名不变。 */
    @Autowired
    private SysMenuService sysMenuService;

    /**
     * 获取用户的菜单权限（来自菜单表的 permissionCode）
     * <p>
     * 查询链路：用户 → 角色 → 菜单 → permissionCode
     * <p>
     * 带 Redis 缓存（10 分钟过期，由 redisCacheManager 管理）。
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    @Cacheable(cacheNames = "menu:permissions", key = "#userId")
    public List<String> getUserPermissions(UUID userId) {
        // 通过角色菜单关联查询用户拥有的菜单，提取 permissionCode
        List<SysMenu> menus = sysRoleMapper.selectAccountMenus(userId);
        List<String> permissions = menus.stream()
                .map(SysMenu::getPermissionCode)
                .filter(Objects::nonNull)
                .filter(code -> !code.isEmpty())
                .distinct()
                .collect(Collectors.toList());

        log.debug("获取用户菜单权限: userId={}, count={}", userId, permissions.size());
        return permissions;
    }

    /**
     * 获取用户的菜单树
     * <p>
     * 查询链路：用户 → 角色 → 菜单（已按 sort_order 排序）
     * <p>
     * 带 Redis 缓存（10 分钟过期）。
     *
     * @param userId 用户ID
     * @return 菜单列表（扁平，由调用方构建树形结构）
     */
    @Cacheable(cacheNames = "menu:tree", key = "#userId")
    public List<SysMenu> getUserMenuTree(UUID userId) {
        log.debug("菜单树缓存未命中，查询数据库: userId={}", userId);
        return sysRoleMapper.selectAccountMenus(userId);
    }

    /**
     * 刷新用户菜单缓存
     * <p>
     * 清除 Redis 中该用户的菜单权限和菜单树缓存
     *
     * @param userId 用户ID
     */
    @CacheEvict(cacheNames = { "menu:permissions", "menu:tree" }, key = "#userId")
    public void refreshUserMenuCache(UUID userId) {
        log.debug("用户菜单缓存已清除: userId={}", userId);
    }

    /**
     * 获取菜单树形结构
     *
     * @return 树形结构列表
     */
    public List<SysMenuTreeVO> getMenuTree() {
        try {
            // 查询所有菜单，按排序字段排序
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());

            List<SysMenu> allMenus = sysMenuMapper.selectListByQuery(queryWrapper);

            // 转换为TreeVO
            List<SysMenuTreeVO> menuVOs = allMenus.stream()
                    .map(this::convertToTreeVO)
                    .collect(Collectors.toList());

            // 构建树形结构
            return buildMenuTree(menuVOs);
        } catch (Exception e) {
            log.error("获取菜单树形结构失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 将SysMenu转换为SysMenuTreeVO
     */
    private SysMenuTreeVO convertToTreeVO(SysMenu menu) {
        SysMenuTreeVO treeVO = new SysMenuTreeVO();
        treeVO.setId(menu.getId());
        treeVO.setMenuName(menu.getMenuName());
        treeVO.setMenuCode(menu.getMenuCode());
        treeVO.setParentId(menu.getParentId());
        if (sysMenuService != null && menu.getParentId() != null) {
            SysMenu parent = sysMenuService.getById(menu.getParentId());
            if (parent != null) {
                treeVO.setParentName(parent.getMenuName());
            }
        }
        treeVO.setMenuType(menu.getMenuType());
        treeVO.setPath(menu.getPath());
        treeVO.setComponent(menu.getComponent());
        treeVO.setRedirect(menu.getRedirect());
        treeVO.setIcon(menu.getIcon());
        treeVO.setTitle(menu.getTitle());
        treeVO.setIsHidden(menu.getIsHidden());
        treeVO.setIsCache(menu.getIsCache());
        treeVO.setIsAffix(menu.getIsAffix());
        treeVO.setPermissionCode(menu.getPermissionCode());
        treeVO.setSortOrder(menu.getSortOrder());
        return treeVO;
    }

    /**
     * 构建菜单树形结构
     */
    private List<SysMenuTreeVO> buildMenuTree(List<SysMenuTreeVO> allMenus) {
        // 顶级菜单的 parentId 为 null，而 Collectors.groupingBy 不接受 null key。
        // 用全 0 UUID 作为根节点哨兵，避免与真实业务 UUID（UUID v7）冲突。
        final UUID rootKey = new UUID(0L, 0L);

        // 按父ID分组（null 归到 rootKey）
        Map<UUID, List<SysMenuTreeVO>> menuMap = allMenus.stream()
                .collect(Collectors.groupingBy(menu ->
                        menu.getParentId() == null ? rootKey : menu.getParentId()));

        // 为每个菜单设置子菜单
        for (SysMenuTreeVO menu : allMenus) {
            List<SysMenuTreeVO> children = menuMap.get(menu.getId());
            if (children != null && !children.isEmpty()) {
                menu.setChildren(children);
            }
        }

        // 返回顶级菜单（parentId 为 null 的菜单，归在 rootKey 下）
        return menuMap.getOrDefault(rootKey, new ArrayList<>());
    }
}
