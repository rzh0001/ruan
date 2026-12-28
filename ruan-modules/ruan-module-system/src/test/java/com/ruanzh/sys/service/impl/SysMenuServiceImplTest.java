package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.sys.dao.SysAppMapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link SysMenuServiceImpl} 按应用隔离的菜单树、导航过滤与 appId 归属校验。
 */
@ExtendWith(MockitoExtension.class)
class SysMenuServiceImplTest {

    @Mock
    private SysMenuMapper sysMenuMapper;

    @Mock
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private SysAppMapper sysAppMapper;

    private SysMenuServiceImpl service;

    private final UUID adminAppId = UUID.fromString("018cc251-f500-7000-8000-000000000001");
    private final UUID pmAppId = UUID.fromString("018cc251-f500-7000-8000-000000000002");
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new SysMenuServiceImpl(sysRoleMenuMapper, sysRoleMapper, sysAppMapper);
        ReflectionTestUtils.setField(service, "mapper", sysMenuMapper);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private SysMenu menu(UUID appId, UUID id, UUID parentId, String name, String permission, Integer hidden) {
        SysMenu menu = new SysMenu();
        menu.setId(id);
        menu.setAppId(appId);
        menu.setParentId(parentId);
        menu.setMenuName(name);
        menu.setMenuCode(name + "-code");
        menu.setMenuType(2);
        menu.setPath("/" + name);
        menu.setTitle(name);
        menu.setIsHidden(hidden == null ? 0 : hidden);
        menu.setIsCache(1);
        menu.setIsAffix(0);
        menu.setPermissionCode(permission);
        menu.setSortOrder(1);
        return menu;
    }

    private SysApp app(UUID id) {
        SysApp app = new SysApp();
        app.setId(id);
        return app;
    }

    private LoginAccount bindAccount(boolean superAdmin, Set<String> permissions) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(superAdmin);
        account.setPermissions(permissions);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        return account;
    }

    private static String sqlOf(ArgumentCaptor<QueryWrapper> captor) {
        return captor.getValue().toSQL().toLowerCase();
    }

    @Test
    void getTreeByAppIdFiltersAndBuildsHierarchyWithParentName() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(adminAppId, rootId, null, "root", "sys:root", 0),
                menu(adminAppId, childId, rootId, "child", "sys:child", 0)));

        List<SysMenuTreeVO> tree = service.getTree(adminAppId);

        assertEquals(1, tree.size());
        assertEquals(rootId, tree.get(0).getId());
        assertEquals(adminAppId, tree.get(0).getAppId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("root", tree.get(0).getChildren().get(0).getParentName());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysMenuMapper).selectListByQuery(captor.capture());
        String sql = sqlOf(captor);
        assertTrue(sql.contains("app_id"), sql);
        assertTrue(sql.contains("sort_order"), sql);
    }

    @Test
    void navigationByAppIdReturnsEmptyForNullAppIdWithoutQuery() {
        assertEquals(List.of(), service.getNavigationTreeByAppId(null));
        verifyNoInteractions(sysMenuMapper, sysRoleMapper);
    }

    @Test
    void navigationByAppIdSuperAdminSeesVisibleMenusOfAppOnly() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        UUID hiddenId = UUID.randomUUID();
        bindAccount(true, Set.of());
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, rootId, null, "root", null, 0),
                menu(pmAppId, childId, rootId, "child", "pm:project:read", 0),
                menu(pmAppId, hiddenId, rootId, "hidden", "pm:hidden", 1)));

        List<SysMenuTreeVO> tree = service.getNavigationTreeByAppId(pmAppId);

        assertEquals(1, tree.size());
        assertEquals(rootId, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals(childId, tree.get(0).getChildren().get(0).getId());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysMenuMapper).selectListByQuery(captor.capture());
        String sql = sqlOf(captor);
        assertTrue(sql.contains("app_id"), sql);
        assertTrue(sql.contains("status"), sql);
        verifyNoInteractions(sysRoleMapper);
    }

    @Test
    void navigationByAppIdNonAdminFiltersByPermissionCodeAndKeepsAncestors() {
        UUID rootId = UUID.randomUUID();
        UUID grantedId = UUID.randomUUID();
        UUID deniedId = UUID.randomUUID();
        bindAccount(false, Set.of("pm:project:read"));
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, rootId, null, "root", null, 0),
                menu(pmAppId, grantedId, rootId, "granted", "pm:project:read", 0),
                menu(pmAppId, deniedId, rootId, "denied", "pm:task:delete", 0)));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());

        List<SysMenuTreeVO> tree = service.getNavigationTreeByAppId(pmAppId);

        assertEquals(1, tree.size());
        assertEquals(rootId, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals(grantedId, tree.get(0).getChildren().get(0).getId());
    }

    @Test
    void navigationByAppIdNonAdminSeesRoleGrantedMenusAndIgnoresOtherApp() {
        UUID rootId = UUID.randomUUID();
        UUID grantedId = UUID.randomUUID();
        UUID otherAppId = UUID.randomUUID();
        bindAccount(false, Set.of());
        SysMenu root = menu(pmAppId, rootId, null, "root", null, 0);
        SysMenu granted = menu(pmAppId, grantedId, rootId, "granted", null, 0);
        SysMenu other = menu(adminAppId, otherAppId, null, "other", null, 0);
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(root, granted));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of(granted, other));

        List<SysMenuTreeVO> tree = service.getNavigationTreeByAppId(pmAppId);

        assertEquals(1, tree.size());
        assertEquals(rootId, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals(grantedId, tree.get(0).getChildren().get(0).getId());
    }

    @Test
    void navigationByAppIdNonAdminIgnoresGrantedMenuFromAnotherAppScope() {
        UUID rootId = UUID.randomUUID();
        UUID grantedId = UUID.randomUUID();
        bindAccount(false, Set.of());
        SysMenu root = menu(pmAppId, rootId, null, "root", null, 0);
        SysMenu granted = menu(pmAppId, grantedId, rootId, "granted", null, 0);
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(root, granted));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());

        assertEquals(List.of(), service.getNavigationTreeByAppId(pmAppId));
    }

    @Test
    void navigationByAppIdNonAdminWithNoPermissionsOrGrantsReturnsEmpty() {
        UUID rootId = UUID.randomUUID();
        bindAccount(false, Set.of());
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, rootId, null, "root", "pm:project:read", 0)));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());

        assertEquals(List.of(), service.getNavigationTreeByAppId(pmAppId));
    }

    @Test
    void navigationByAppIdHidesWholeBranchWhenAncestorHiddenOrInactive() {
        UUID hiddenParentId = UUID.randomUUID();
        UUID visibleChildId = UUID.randomUUID();
        UUID visibleRootId = UUID.randomUUID();
        bindAccount(false, Set.of("pm:task:read", "pm:project:read"));
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, visibleRootId, null, "root", "pm:project:read", 0),
                menu(pmAppId, hiddenParentId, visibleRootId, "hidden-parent", null, 1),
                menu(pmAppId, visibleChildId, hiddenParentId, "child", "pm:task:read", 0)));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());

        List<SysMenuTreeVO> tree = service.getNavigationTreeByAppId(pmAppId);

        assertEquals(1, tree.size(), "隐藏父菜单的整枝应隐藏，不能只剩根或把子菜单挂到根");
        assertEquals(visibleRootId, tree.get(0).getId());
        assertTrue(tree.get(0).getChildren() == null || tree.get(0).getChildren().isEmpty(),
                "隐藏分支不得出现在导航树中");
    }

    @Test
    void navigationByAppIdDropsChildWhoseParentIsInactiveAndMissingFromQuery() {
        UUID missingParentId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        bindAccount(true, Set.of());
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, childId, missingParentId, "orphan-child", "pm:task:read", 0)));

        List<SysMenuTreeVO> tree = service.getNavigationTreeByAppId(pmAppId);

        assertEquals(List.of(), tree, "父菜单停用（查询不返回）时子菜单整枝不可见，不静默丢节点");
    }

    @Test
    void navigationByAppIdAnonymousReturnsEmpty() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, UUID.randomUUID(), null, "root", null, 0)));

        assertEquals(List.of(), service.getNavigationTreeByAppId(pmAppId));
        verifyNoInteractions(sysRoleMapper);
    }

    @Test
    void navigationByAppIdLoggedInWithoutAccountReturnsEmpty() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, null));
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(pmAppId, UUID.randomUUID(), null, "root", null, 0)));

        assertEquals(List.of(), service.getNavigationTreeByAppId(pmAppId));
    }

    @Test
    void legacyNavigationTreeReturnsVisibleMenusWithoutAppFilter() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        UUID hiddenId = UUID.randomUUID();
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(adminAppId, rootId, null, "root", null, 0),
                menu(adminAppId, childId, rootId, "child", null, 0),
                menu(adminAppId, hiddenId, rootId, "hidden", null, 1)));

        List<SysMenuTreeVO> tree = service.getNavigationTree();

        assertEquals(1, tree.size());
        assertEquals(rootId, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals(childId, tree.get(0).getChildren().get(0).getId());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysMenuMapper).selectListByQuery(captor.capture());
        String sql = sqlOf(captor);
        assertTrue(!sql.contains("app_id"), "旧调用不应按 app_id 过滤: " + sql);
    }

    @Test
    void getTreeWithoutAppIdReturnsAllMenus() {
        UUID rootId = UUID.randomUUID();
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu(adminAppId, rootId, null, "root", null, 0)));

        assertEquals(1, service.getTree().size());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysMenuMapper).selectListByQuery(captor.capture());
        assertTrue(!sqlOf(captor).contains("app_id"));
    }

    @Test
    void createCheckRejectsMissingEntityAppAndParent() {
        assertThrows(BusinessException.class, () -> service.createCheck(null));
        assertThrows(BusinessException.class, () -> service.createCheck(new SysMenu()));

        SysMenu noApp = new SysMenu();
        assertThrows(BusinessException.class, () -> service.createCheck(noApp));

        SysMenu missingApp = new SysMenu();
        missingApp.setAppId(pmAppId);
        when(sysAppMapper.selectOneById(pmAppId)).thenReturn(null);
        BusinessException appError = assertThrows(BusinessException.class,
                () -> service.createCheck(missingApp));
        assertEquals("归属应用不存在", appError.getMessage());

        SysMenu missingParent = new SysMenu();
        missingParent.setAppId(pmAppId);
        missingParent.setParentId(UUID.randomUUID());
        when(sysAppMapper.selectOneById(pmAppId)).thenReturn(app(pmAppId));
        when(sysMenuMapper.selectOneById(missingParent.getParentId())).thenReturn(null);
        BusinessException parentError = assertThrows(BusinessException.class,
                () -> service.createCheck(missingParent));
        assertEquals("上级菜单不存在", parentError.getMessage());
    }

    @Test
    void createCheckRejectsParentFromAnotherApp() {
        UUID parentId = UUID.randomUUID();
        SysMenu child = new SysMenu();
        child.setAppId(pmAppId);
        child.setParentId(parentId);
        when(sysAppMapper.selectOneById(pmAppId)).thenReturn(app(pmAppId));
        SysMenu parent = menu(adminAppId, parentId, null, "admin-root", null, 0);
        when(sysMenuMapper.selectOneById(parentId)).thenReturn(parent);

        BusinessException error = assertThrows(BusinessException.class, () -> service.createCheck(child));
        assertEquals("上级菜单必须与当前菜单属于同一应用", error.getMessage());
    }

    @Test
    void createCheckAcceptsParentFromSameApp() {
        UUID parentId = UUID.randomUUID();
        SysMenu child = new SysMenu();
        child.setAppId(pmAppId);
        child.setParentId(parentId);
        when(sysAppMapper.selectOneById(pmAppId)).thenReturn(app(pmAppId));
        when(sysMenuMapper.selectOneById(parentId))
                .thenReturn(menu(pmAppId, parentId, null, "pm-root", null, 0));

        assertDoesNotThrow(() -> service.createCheck(child));
    }

    @Test
    void updateCheckRejectsMissingEntityOrApp() {
        assertThrows(BusinessException.class, () -> service.updateCheck(null));
        SysMenu noId = new SysMenu();
        assertThrows(BusinessException.class, () -> service.updateCheck(noId));

        UUID id = UUID.randomUUID();
        SysMenu missing = new SysMenu();
        missing.setId(id);
        missing.setAppId(pmAppId);
        when(sysMenuMapper.selectOneById(id)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.updateCheck(missing));
    }

    @Test
    void updateCheckRejectsCrossAppMigration() {
        UUID id = UUID.randomUUID();
        SysMenu existing = menu(adminAppId, id, null, "menu", null, 0);
        SysMenu update = menu(pmAppId, id, null, "menu", null, 0);
        when(sysMenuMapper.selectOneById(id)).thenReturn(existing);

        BusinessException error = assertThrows(BusinessException.class, () -> service.updateCheck(update));
        assertEquals("禁止跨应用迁移菜单", error.getMessage());
    }

    @Test
    void updateCheckRejectsSelfParentAndCycle() {
        UUID id = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        SysMenu existing = menu(pmAppId, id, null, "menu", null, 0);
        when(sysMenuMapper.selectOneById(id)).thenReturn(existing);
        when(sysAppMapper.selectOneById(pmAppId)).thenReturn(app(pmAppId));

        SysMenu selfParent = menu(pmAppId, id, id, "menu", null, 0);
        BusinessException selfError = assertThrows(BusinessException.class,
                () -> service.updateCheck(selfParent));
        assertEquals("上级菜单不能是自身", selfError.getMessage());

        SysMenu cycle = menu(pmAppId, id, parentId, "menu", null, 0);
        when(sysMenuMapper.selectOneById(parentId)).thenReturn(
                menu(pmAppId, parentId, id, "parent", null, 0));
        BusinessException cycleError = assertThrows(BusinessException.class, () -> service.updateCheck(cycle));
        assertEquals("上级菜单不能形成循环引用", cycleError.getMessage());
    }

    @Test
    void updateCheckAcceptsSameAppParent() {
        UUID id = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        SysMenu existing = menu(pmAppId, id, null, "menu", null, 0);
        SysMenu update = menu(pmAppId, id, parentId, "menu", null, 0);
        when(sysMenuMapper.selectOneById(id)).thenReturn(existing);
        when(sysAppMapper.selectOneById(pmAppId)).thenReturn(app(pmAppId));
        when(sysMenuMapper.selectOneById(parentId))
                .thenReturn(menu(pmAppId, parentId, null, "parent", null, 0));

        assertDoesNotThrow(() -> service.updateCheck(update));
    }

    @Test
    void deleteCheckRejectsMenuWithChildren() {
        UUID id = UUID.randomUUID();
        when(sysMenuMapper.selectOneById(id)).thenReturn(menu(pmAppId, id, null, "root", null, 0));
        when(sysMenuMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(2L);

        BusinessException error = assertThrows(BusinessException.class, () -> service.deleteCheck(id));
        assertTrue(error.getMessage().contains("存在子菜单"), error.getMessage());
    }

    @Test
    void deleteCheckAllowsLeafMenu() {
        UUID id = UUID.randomUUID();
        when(sysMenuMapper.selectOneById(id)).thenReturn(menu(pmAppId, id, null, "leaf", null, 0));
        when(sysMenuMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);

        assertDoesNotThrow(() -> service.deleteCheck(id));
    }

    @Test
    void batchDeleteCheckRejectsWhenAnyMenuHasChildren() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        when(sysMenuMapper.selectListByIds(List.of(id1, id2))).thenReturn(List.of(
                menu(pmAppId, id1, null, "a", null, 0),
                menu(pmAppId, id2, null, "b", null, 0)));
        when(sysMenuMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.batchDeleteCheck(List.of(id1, id2)));
        assertTrue(error.getMessage().contains("存在子菜单"), error.getMessage());
    }
}
