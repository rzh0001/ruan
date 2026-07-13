package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.util.RedisUtil;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private static final String MENU_PERMISSION_CACHE_PREFIX = "menu:permissions:";
    private static final String MENU_TREE_CACHE_PREFIX = "menu:tree:";

    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMapper sysRoleMapper;
    private final RedisUtil redisUtil;

    /**
     * 获取用户的菜单权限（来自菜单表的 permissionCode）
     * <p>
     * 查询链路：用户 → 角色 → 菜单 → permissionCode
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    public List<String> getUserPermissions(Long userId) {
        try {
            // 1. 尝试从缓存获取
            String cacheKey = MENU_PERMISSION_CACHE_PREFIX + userId;
            Object cached = redisUtil.get(cacheKey);
            if (cached instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> result = (List<String>) cached;
                log.debug("菜单权限缓存命中: userId={}", userId);
                return result;
            }

            // 2. 通过角色菜单关联查询用户拥有的菜单，提取 permissionCode
            List<SysMenu> menus = sysRoleMapper.selectAccountMenus(userId);
            List<String> permissions = menus.stream()
                    .map(SysMenu::getPermissionCode)
                    .filter(Objects::nonNull)
                    .filter(code -> !code.isEmpty())
                    .distinct()
                    .collect(Collectors.toList());

            // 3. 写入缓存（10 分钟过期，与接口权限缓存一致）
            redisUtil.set(cacheKey, permissions, 600);
            log.debug("获取用户菜单权限: userId={}, count={}", userId, permissions.size());
            return permissions;
        } catch (Exception e) {
            log.error("获取用户权限失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取用户的菜单树
     * <p>
     * 查询链路：用户 → 角色 → 菜单（已按 sort_order 排序）
     *
     * @param userId 用户ID
     * @return 菜单列表（扁平，由调用方构建树形结构）
     */
    public List<SysMenu> getUserMenuTree(Long userId) {
        try {
            // 1. 尝试从缓存获取
            String cacheKey = MENU_TREE_CACHE_PREFIX + userId;
            Object cached = redisUtil.get(cacheKey);
            if (cached instanceof List) {
                @SuppressWarnings("unchecked")
                List<SysMenu> result = (List<SysMenu>) cached;
                log.debug("菜单树缓存命中: userId={}", userId);
                return result;
            }

            // 2. 通过角色菜单关联查询用户可用的菜单
            List<SysMenu> menus = sysRoleMapper.selectAccountMenus(userId);

            // 3. 写入缓存（10 分钟过期）
            redisUtil.set(cacheKey, menus, 600);
            log.debug("获取用户菜单树: userId={}, count={}", userId, menus.size());
            return menus;
        } catch (Exception e) {
            log.error("获取用户菜单树失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 刷新用户菜单缓存
     * <p>
     * 清除 Redis 中该用户的菜单权限和菜单树缓存
     *
     * @param userId 用户ID
     */
    public void refreshUserMenuCache(Long userId) {
        try {
            String permCacheKey = MENU_PERMISSION_CACHE_PREFIX + userId;
            String treeCacheKey = MENU_TREE_CACHE_PREFIX + userId;
            redisUtil.delete(permCacheKey);
            redisUtil.delete(treeCacheKey);
            log.debug("用户菜单缓存已清除: userId={}", userId);
        } catch (Exception e) {
            log.error("刷新用户菜单缓存失败: userId={}", userId, e);
        }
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
        // 按父ID分组
        Map<Long, List<SysMenuTreeVO>> menuMap = allMenus.stream()
                .collect(Collectors.groupingBy(menu -> menu.getParentId() == null ? 0L : menu.getParentId()));
        
        // 为每个菜单设置子菜单
        for (SysMenuTreeVO menu : allMenus) {
            List<SysMenuTreeVO> children = menuMap.get(menu.getId());
            if (children != null && !children.isEmpty()) {
                menu.setChildren(children);
            }
        }
        
        // 返回顶级菜单（parentId为0或null的菜单）
        return menuMap.getOrDefault(0L, new ArrayList<>());
    }
}
