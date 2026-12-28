package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysAppMapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU;
import static com.mybatisflex.core.query.QueryMethods.column;

/**
 * 菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl extends BaseServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {

    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysAppMapper sysAppMapper;

    @Override
    public List<SysMenuTreeVO> getTree() {
        return getTree(null);
    }

    @Override
    public List<SysMenuTreeVO> getTree(UUID appId) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (appId != null) {
            queryWrapper.where(SYS_MENU.APP_ID.eq(appId));
        }
        queryWrapper.orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());
        List<SysMenu> allRecords = getMapper().selectListByQuery(queryWrapper);
        return buildTreeWithParentNames(allRecords);
    }

    @Override
    @Deprecated
    public List<SysMenuTreeVO> getNavigationTree() {
        List<SysMenu> allRecords = getMapper().selectListByQuery(QueryWrapper.create()
                .orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc()));
        if (allRecords == null || allRecords.isEmpty()) {
            return new ArrayList<>();
        }
        Map<UUID, SysMenu> allById = indexMenus(allRecords);
        List<SysMenu> visibleMenus = allRecords.stream().filter(this::isVisible).toList();
        if (visibleMenus.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysMenuTreeVO> treeVOs = visibleMenus.stream()
                .map(menu -> convertToTreeVO(menu, allById))
                .toList();
        return buildTree(treeVOs, null);
    }

    @Override
    public List<SysMenuTreeVO> getNavigationTreeByAppId(UUID appId) {
        if (appId == null) {
            return new ArrayList<>();
        }
        List<SysMenu> appMenus = getMapper().selectListByQuery(QueryWrapper.create()
                .where(SYS_MENU.APP_ID.eq(appId))
                .and(column("status").eq(1).or(column("status").isNull()))
                .orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc()));
        if (appMenus == null || appMenus.isEmpty()) {
            return new ArrayList<>();
        }
        Map<UUID, SysMenu> allById = indexMenus(appMenus);
        List<SysMenu> visibleMenus = appMenus.stream().filter(this::isVisible).toList();
        if (visibleMenus.isEmpty()) {
            return new ArrayList<>();
        }
        LoginAccount account = currentLoginAccount();
        if (account == null) {
            return new ArrayList<>();
        }
        List<SysMenu> allowedMenus;
        if (isSuperAdmin(account)) {
            allowedMenus = visibleMenus;
        } else {
            allowedMenus = resolveUserVisibleMenus(appId, appMenus, visibleMenus, account);
        }
        Map<UUID, SysMenu> allowedById = indexMenus(allowedMenus);
        List<SysMenu> orderedAllowed = appMenus.stream()
                .filter(menu -> menu != null && allowedById.containsKey(menu.getId()))
                .toList();
        List<SysMenuTreeVO> treeVOs = orderedAllowed.stream()
                .map(menu -> convertToTreeVO(menu, allById))
                .toList();
        return buildTree(treeVOs, null);
    }

    /**
     * 计算普通用户在某应用下的可见菜单：
     * 菜单 permission_code 命中账户权限，或经 sys_role_menu 授权；
     * 随后补齐可见祖先链。任一祖先被隐藏或停用（不在 visibleMenus）时整枝隐藏，避免子菜单静默丢失。
     */
    private List<SysMenu> resolveUserVisibleMenus(UUID appId, List<SysMenu> appMenus,
                                                  List<SysMenu> visibleMenus, LoginAccount account) {
        Map<UUID, SysMenu> allById = indexMenus(appMenus);
        Map<UUID, SysMenu> visibleById = indexMenus(visibleMenus);
        Map<UUID, SysMenu> allowedById = new LinkedHashMap<>();
        Set<String> permissions = account.getPermissions() == null ? Set.of() : account.getPermissions();
        for (SysMenu menu : visibleMenus) {
            if (hasPermissionCode(menu, permissions)) {
                allowedById.put(menu.getId(), menu);
            }
        }
        if (account.getId() != null) {
            List<SysMenu> granted = sysRoleMapper.selectAccountMenus(account.getId());
            if (granted != null) {
                for (SysMenu menu : granted) {
                    if (menu == null || !appId.equals(menu.getAppId())) {
                        continue;
                    }
                    SysMenu visible = visibleById.get(menu.getId());
                    if (visible != null) {
                        allowedById.put(visible.getId(), visible);
                    }
                }
            }
        }
        Map<UUID, SysMenu> result = new LinkedHashMap<>();
        for (SysMenu menu : allowedById.values()) {
            List<SysMenu> ancestors = visibleAncestorChain(menu, allById, visibleById);
            if (ancestors == null) {
                continue;
            }
            result.put(menu.getId(), menu);
            for (SysMenu ancestor : ancestors) {
                result.putIfAbsent(ancestor.getId(), ancestor);
            }
        }
        return new ArrayList<>(result.values());
    }

    /**
     * 返回菜单到根的可见祖先链；任一祖先缺失（停用/跨应用）或隐藏时返回 null（整枝隐藏）。
     */
    private List<SysMenu> visibleAncestorChain(SysMenu menu, Map<UUID, SysMenu> allById,
                                               Map<UUID, SysMenu> visibleById) {
        List<SysMenu> ancestors = new ArrayList<>();
        Set<UUID> visited = new LinkedHashSet<>();
        UUID cursor = menu.getParentId();
        while (cursor != null) {
            if (!visited.add(cursor)) {
                return null;
            }
            SysMenu parent = allById.get(cursor);
            if (parent == null || !visibleById.containsKey(cursor)) {
                return null;
            }
            ancestors.add(parent);
            cursor = parent.getParentId();
        }
        return ancestors;
    }

    private boolean hasPermissionCode(SysMenu menu, Set<String> permissions) {
        if (menu == null || permissions == null || permissions.isEmpty()) {
            return false;
        }
        String code = menu.getPermissionCode();
        if (code == null || code.isBlank()) {
            return false;
        }
        return permissions.contains(code) || permissions.contains(code.trim());
    }

    private LoginAccount currentLoginAccount() {
        try {
            return SaTokenUtils.getLoginAccount();
        } catch (Exception e) {
            log.warn("读取当前登录账户失败，导航按未登录处理", e);
            return null;
        }
    }

    private boolean isSuperAdmin(LoginAccount account) {
        return account.isSuperAdmin() || account.hasRole("admin");
    }

    private boolean isVisible(SysMenu menu) {
        return menu != null && (menu.getIsHidden() == null || menu.getIsHidden() != 1);
    }

    private List<SysMenuTreeVO> buildTreeWithParentNames(List<SysMenu> menus) {
        if (menus == null || menus.isEmpty()) {
            return new ArrayList<>();
        }
        Map<UUID, SysMenu> allById = indexMenus(menus);
        List<SysMenuTreeVO> treeVOs = menus.stream()
                .map(menu -> convertToTreeVO(menu, allById))
                .toList();
        return buildTree(treeVOs, null);
    }

    private Map<UUID, SysMenu> indexMenus(List<SysMenu> menus) {
        Map<UUID, SysMenu> result = new LinkedHashMap<>();
        if (menus == null) {
            return result;
        }
        for (SysMenu menu : menus) {
            if (menu != null && menu.getId() != null) {
                result.putIfAbsent(menu.getId(), menu);
            }
        }
        return result;
    }

    /**
     * 将实体转换为TreeVO。
     */
    private SysMenuTreeVO convertToTreeVO(SysMenu entity, Map<UUID, SysMenu> parentMap) {
        SysMenuTreeVO treeVO = new SysMenuTreeVO();
        treeVO.setId(entity.getId());
        treeVO.setAppId(entity.getAppId());
        treeVO.setMenuName(entity.getMenuName());
        treeVO.setMenuCode(entity.getMenuCode());
        treeVO.setParentId(entity.getParentId());
        if (entity.getParentId() != null && parentMap != null) {
            SysMenu parent = parentMap.get(entity.getParentId());
            if (parent != null) {
                treeVO.setParentName(parent.getMenuName());
            }
        }
        treeVO.setMenuType(entity.getMenuType());
        treeVO.setPath(entity.getPath());
        treeVO.setComponent(entity.getComponent());
        treeVO.setRedirect(entity.getRedirect());
        treeVO.setIcon(entity.getIcon());
        treeVO.setTitle(entity.getTitle());
        treeVO.setIsHidden(entity.getIsHidden());
        treeVO.setIsCache(entity.getIsCache());
        treeVO.setIsAffix(entity.getIsAffix());
        treeVO.setPermissionCode(entity.getPermissionCode());
        treeVO.setSortOrder(entity.getSortOrder());
        return treeVO;
    }

    /**
     * 构建树形结构。
     */
    private List<SysMenuTreeVO> buildTree(List<SysMenuTreeVO> allRecords, UUID parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new ArrayList<>();
        }
        final UUID rootKey = new UUID(0L, 0L);
        Map<UUID, List<SysMenuTreeVO>> recordMap = new LinkedHashMap<>();
        for (SysMenuTreeVO record : allRecords) {
            UUID key = record.getParentId() == null ? rootKey : record.getParentId();
            recordMap.computeIfAbsent(key, ignored -> new ArrayList<>()).add(record);
        }
        for (SysMenuTreeVO record : allRecords) {
            List<SysMenuTreeVO> children = recordMap.get(record.getId());
            if (children != null && !children.isEmpty()) {
                record.setChildren(children);
            }
        }
        if (parentId != null) {
            return recordMap.getOrDefault(parentId, new ArrayList<>());
        }
        return recordMap.getOrDefault(rootKey, new ArrayList<>());
    }

    @Override
    public SysMenu createCheck(SysMenu entity) {
        validateMenu(entity, false);
        return entity;
    }

    @Override
    public SysMenu updateCheck(SysMenu entity) {
        if (entity == null || entity.getId() == null) {
            throw new BusinessException("菜单不存在");
        }
        SysMenu existing = getById(entity.getId());
        if (existing == null) {
            throw new BusinessException("菜单不存在");
        }
        if (entity.getAppId() == null) {
            throw new BusinessException("归属应用不能为空");
        }
        if (existing.getAppId() != null && !existing.getAppId().equals(entity.getAppId())) {
            throw new BusinessException("禁止跨应用迁移菜单");
        }
        validateMenu(entity, true);
        return entity;
    }

    private void validateMenu(SysMenu entity, boolean updating) {
        if (entity == null) {
            throw new BusinessException("菜单不能为空");
        }
        if (entity.getAppId() == null) {
            throw new BusinessException("归属应用不能为空");
        }
        SysApp app = sysAppMapper.selectOneById(entity.getAppId());
        if (app == null) {
            throw new BusinessException("归属应用不存在");
        }
        UUID parentId = entity.getParentId();
        if (parentId == null) {
            return;
        }
        if (updating && parentId.equals(entity.getId())) {
            throw new BusinessException("上级菜单不能是自身");
        }
        SysMenu parent = getById(parentId);
        if (parent == null) {
            throw new BusinessException("上级菜单不存在");
        }
        if (!Objects.equals(parent.getAppId(), entity.getAppId())) {
            throw new BusinessException("上级菜单必须与当前菜单属于同一应用");
        }
        if (updating) {
            Set<UUID> visited = new HashSet<>();
            UUID cursor = parentId;
            while (cursor != null && visited.add(cursor)) {
                SysMenu cursorMenu = cursor.equals(parentId) ? parent : getById(cursor);
                if (cursorMenu == null) {
                    break;
                }
                if (entity.getId() != null && entity.getId().equals(cursorMenu.getId())) {
                    throw new BusinessException("上级菜单不能形成循环引用");
                }
                cursor = cursorMenu.getParentId();
            }
        }
    }

    /**
     * 删除前检查：存在子菜单时禁止删除，避免产生悬空子菜单与导航丢节点。
     */
    @Override
    public SysMenu deleteCheck(Serializable id) {
        SysMenu menu = super.deleteCheck(id);
        ensureNoChildren(List.of(menu.getId()));
        return menu;
    }

    @Override
    public List<SysMenu> batchDeleteCheck(List<? extends Serializable> ids) {
        List<SysMenu> menus = super.batchDeleteCheck(ids);
        List<UUID> menuIds = menus.stream()
                .filter(Objects::nonNull)
                .map(SysMenu::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        ensureNoChildren(menuIds);
        return menus;
    }

    private void ensureNoChildren(List<UUID> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        long childCount = getMapper().selectCountByQuery(QueryWrapper.create()
                .where(SYS_MENU.PARENT_ID.in(menuIds)));
        if (childCount > 0) {
            throw new BusinessException("存在子菜单，禁止删除，请先删除或迁移子菜单");
        }
    }

    /**
     * 删除菜单成功后软删其关联行：sys_role_menu（按 menu_id）。
     */
    @Override
    public void deleteSuccess(SysMenu entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        softDeleteMenuRelations(List.of(entity.getId()));
    }

    /** 批量删除菜单：按菜单 id 列表一次性 IN 软删其角色菜单关联行（同一事务）。 */
    @Override
    public void batchDeleteSuccess(List<SysMenu> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }
        List<UUID> menuIds = entities.stream()
                .filter(Objects::nonNull)
                .map(SysMenu::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        softDeleteMenuRelations(menuIds);
    }

    /**
     * 软删指定菜单的 sys_role_menu 关联行。
     */
    private void softDeleteMenuRelations(List<UUID> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        SystemContext.runAsInternal(() -> {
            sysRoleMenuMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRoleMenu::getMenuId).in(menuIds));
        });
    }
}
