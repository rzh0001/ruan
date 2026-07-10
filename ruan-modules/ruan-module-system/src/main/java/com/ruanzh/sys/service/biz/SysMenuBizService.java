package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

    /**
     * 获取用户的菜单权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    public List<String> getUserPermissions(Long userId) {
        try {
            // TODO: 实现获取用户权限的逻辑
            // 这里需要根据用户ID查询用户拥有的菜单权限
            // 可能需要关联用户角色、角色菜单等表
            log.debug("获取用户权限: userId={}", userId);
            return new ArrayList<>();
        } catch (Exception e) {
            log.error("获取用户权限失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取用户的菜单树
     *
     * @param userId 用户ID
     * @return 菜单树
     */
    public List<SysMenu> getUserMenuTree(Long userId) {
        try {
            // TODO: 实现获取用户菜单树的逻辑
            // 这里需要根据用户ID查询用户可访问的菜单，并构建树形结构
            log.debug("获取用户菜单树: userId={}", userId);
            return new ArrayList<>();
        } catch (Exception e) {
            log.error("获取用户菜单树失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 刷新用户菜单缓存
     *
     * @param userId 用户ID
     */
    public void refreshUserMenuCache(Long userId) {
        try {
            // TODO: 实现刷新用户菜单缓存的逻辑
            // 这里可以清除Redis缓存或其他缓存机制
            log.debug("刷新用户菜单缓存: userId={}", userId);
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
