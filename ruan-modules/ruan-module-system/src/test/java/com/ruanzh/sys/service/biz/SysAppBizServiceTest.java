package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.service.SysAppService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link SysAppBizService} 应用可见性推导：超管全量、授权菜单、权限码命中、停用过滤与 fail-closed。
 */
@ExtendWith(MockitoExtension.class)
class SysAppBizServiceTest {

    @Mock
    private SysAppService sysAppService;

    @Mock
    private SysMenuMapper sysMenuMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    private SysAppBizService service;

    private final UUID adminAppId = UUID.fromString("018cc251-f500-7000-8000-000000000001");
    private final UUID pmAppId = UUID.fromString("018cc251-f500-7000-8000-000000000002");
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new SysAppBizService(sysAppService, sysMenuMapper, sysRoleMapper);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private SysApp app(UUID id, String code, int sort) {
        SysApp app = new SysApp();
        app.setId(id);
        app.setAppCode(code);
        app.setAppName(code);
        app.setBasePath("/" + code);
        app.setDefaultPath("/" + code);
        app.setSortOrder(sort);
        app.setStatus(1);
        return app;
    }

    private LoginAccount account(Set<String> permissions) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setPermissions(permissions);
        return account;
    }

    private SysMenu menu(UUID appId, String permissionCode) {
        SysMenu menu = new SysMenu();
        menu.setId(UUID.randomUUID());
        menu.setAppId(appId);
        menu.setPermissionCode(permissionCode);
        menu.setIsHidden(0);
        return menu;
    }

    private void bind(LoginAccount account) {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @Test
    void superAdminSeesAllEnabledAppsAndQueryFiltersStatus() {
        SysApp adminApp = app(adminAppId, "ruan-admin", 10);
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(adminApp, pmApp));
        LoginAccount superAdmin = account(Set.of());
        superAdmin.setSuperAdmin(true);
        bind(superAdmin);

        List<SysApp> result = service.listVisibleApps();

        assertEquals(List.of(adminApp, pmApp), result);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysAppService).list(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("status"), sql);
        assertTrue(sql.contains("sort_order"), sql);
        verifyNoInteractions(sysRoleMapper, sysMenuMapper);
    }

    @Test
    void adminRoleSeesAllEnabledApps() {
        SysApp adminApp = app(adminAppId, "ruan-admin", 10);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(adminApp));
        LoginAccount account = account(Set.of());
        account.setRoles(List.of("admin"));
        bind(account);

        assertEquals(List.of(adminApp), service.listVisibleApps());
        verifyNoInteractions(sysRoleMapper, sysMenuMapper);
    }

    @Test
    void userSeesAppOfAuthorizedVisibleMenu() {
        SysApp adminApp = app(adminAppId, "ruan-admin", 10);
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(adminApp, pmApp));
        SysMenu pmMenu = menu(pmAppId, null);
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of(pmMenu));
        bind(account(Set.of()));

        assertEquals(List.of(pmApp), service.listVisibleApps());
        verify(sysMenuMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void userDoesNotSeeAppWhoseOnlyAuthorizedMenuIsHidden() {
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(pmApp));
        SysMenu hidden = menu(pmAppId, null);
        hidden.setIsHidden(1);
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of(hidden));
        bind(account(Set.of()));

        assertEquals(List.of(), service.listVisibleApps());
    }

    @Test
    void userSeesAppWhoseMenuPermissionCodeMatchesAccountPermissions() {
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(pmApp));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(menu(pmAppId, "pm:project:read")));
        bind(account(Set.of("pm:project:read")));

        assertEquals(List.of(pmApp), service.listVisibleApps());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysMenuMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("app_id"), sql);
        assertTrue(sql.contains("is_hidden"), sql);
        assertTrue(sql.contains("status"), sql);
    }

    @Test
    void userDoesNotSeeAppWhenPermissionCodeDoesNotMatch() {
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(pmApp));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(menu(pmAppId, "pm:project:read")));
        bind(account(Set.of("sys:user:read")));

        assertEquals(List.of(), service.listVisibleApps());
    }

    @Test
    void userSeesAppWhenBothMenuGrantAndPermissionCodeHitDeduplicated() {
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(pmApp));
        SysMenu granted = menu(pmAppId, null);
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of(granted));
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(menu(pmAppId, "pm:project:read")));
        bind(account(Set.of("pm:project:read")));

        assertEquals(List.of(pmApp), service.listVisibleApps());
    }

    @Test
    void userWithoutMenusOrPermissionsSeesNothing() {
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(pmApp));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of());
        bind(account(Set.of()));

        assertEquals(List.of(), service.listVisibleApps());
        verify(sysMenuMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void anonymousSeesNothingAndSkipsQueries() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));

        assertEquals(List.of(), service.listVisibleApps());
        verifyNoInteractions(sysAppService, sysRoleMapper, sysMenuMapper);
    }

    @Test
    void loggedInWithMissingAccountFailsClosed() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, null));

        assertEquals(List.of(), service.listVisibleApps());
        verifyNoInteractions(sysAppService, sysRoleMapper, sysMenuMapper);
    }

    @Test
    void noSnapshotFailsClosedWhenSaTokenUnavailable() {
        LoginAccountContext.clear();

        assertEquals(List.of(), service.listVisibleApps());
        verifyNoInteractions(sysAppService, sysRoleMapper, sysMenuMapper);
    }

    @Test
    void emptyEnabledAppsShortCircuits() {
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of());
        bind(account(Set.of("pm:project:read")));

        assertEquals(List.of(), service.listVisibleApps());
        verifyNoInteractions(sysRoleMapper, sysMenuMapper);
    }

    @Test
    void appWithoutIdNeverConsideredVisibleForNormalUser() {
        SysApp noId = app(null, "broken", 10);
        SysApp pmApp = app(pmAppId, "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(noId, pmApp));
        when(sysRoleMapper.selectAccountMenus(accountId)).thenReturn(List.of(menu(pmAppId, null)));
        bind(account(Set.of()));

        assertEquals(List.of(pmApp), service.listVisibleApps());
    }
}
