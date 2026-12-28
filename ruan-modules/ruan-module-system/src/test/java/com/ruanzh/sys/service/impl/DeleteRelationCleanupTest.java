package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.CPI;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.dao.SysAccountDeptMapper;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.dao.SysAppMapper;
import com.ruanzh.sys.dao.SysDataPermissionMapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.biz.PermissionCacheComponent;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 删主表时显式清理关联行（逻辑删），按 id 列表一次性 {@code IN} 批量清理。
 *
 * <p>逻辑删除是 UPDATE，外键 {@code ON DELETE CASCADE} 不触发，因此删除主表时必须在业务层
 * 用关联表的 {@code deleteByQuery} 把关联行软删（{@code deleted=1, delete_time=<毫秒>}）。
 * 为消除批量删除时的 N+1：每个关联表只执行 <b>1 条</b> {@code UPDATE ... WHERE xxx_id IN (...)}，
 * 条件列分别为 account_id / role_id / menu_id / permission_id。</p>
 *
 * <p>本测试用 Mockito 捕获各 Service {@code deleteSuccess}/{@code batchDeleteSuccess} 对关联 Mapper
 * 的 {@code deleteByQuery} 调用，断言：调用次数（批量恒为 1 次/关联表）、条件列、IN 条件及全部 id 绑定值，
 * 以及「只清一次、不误删其它主键」。纯单测，不连库、不启动 Spring。</p>
 */
@ExtendWith(MockitoExtension.class)
class DeleteRelationCleanupTest {

    @Mock
    private SysAccountMapper sysAccountMapper;
    @Mock
    private SysAccountRoleMapper sysAccountRoleMapper;
    @Mock
    private SysAccountDeptMapper sysAccountDeptMapper;
    @Mock
    private SysDataPermissionMapper sysDataPermissionMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private SysRoleMenuMapper sysRoleMenuMapper;
    @Mock
    private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock
    private SysMenuMapper sysMenuMapper;
    @Mock
    private SysAppMapper sysAppMapper;
    @Mock
    private SysPermissionMapper sysPermissionMapper;
    @Mock
    private PasswordPolicyService passwordPolicyService;
    @Mock
    private PermissionCacheComponent permissionCacheComponent;
    @Mock
    private SysAccountBizService sysAccountBizService;
    @Mock
    private com.ruanzh.util.RedisUtil redisUtil;

    private SysAccountServiceImpl accountService;
    private SysRoleServiceImpl roleService;
    private SysMenuServiceImpl menuService;
    private SysPermissionServiceImpl permissionService;

    @BeforeEach
    void setUp() {
        accountService = new SysAccountServiceImpl(passwordPolicyService, sysRoleMapper,
                sysAccountRoleMapper, sysAccountDeptMapper, sysDataPermissionMapper, redisUtil);
        ReflectionTestUtils.setField(accountService, "mapper", sysAccountMapper);

        roleService = new SysRoleServiceImpl(sysAccountBizService, sysRoleMenuMapper,
                sysRolePermissionMapper, sysAccountRoleMapper);
        ReflectionTestUtils.setField(roleService, "mapper", sysRoleMapper);

        menuService = new SysMenuServiceImpl(sysRoleMenuMapper, sysRoleMapper, sysAppMapper);
        ReflectionTestUtils.setField(menuService, "mapper", sysMenuMapper);

        permissionService = new SysPermissionServiceImpl(sysRolePermissionMapper, permissionCacheComponent,
                sysAccountBizService);
        ReflectionTestUtils.setField(permissionService, "mapper", sysPermissionMapper);
    }

    private SysAccount account(UUID id) {
        SysAccount account = new SysAccount();
        account.setId(id);
        return account;
    }

    private SysRole role(UUID id) {
        SysRole role = new SysRole();
        role.setId(id);
        return role;
    }

    private SysMenu menu(UUID id) {
        SysMenu menu = new SysMenu();
        menu.setId(id);
        return menu;
    }

    private SysPermission permission(UUID id) {
        SysPermission permission = new SysPermission();
        permission.setId(id);
        return permission;
    }

    // ==================== 单条删除：各主表清理对应关联行（IN 单元素等价） ====================

    @Test
    void deleteAccount_softDeletesAccountRoleAccountDeptAndDataPermission() {
        UUID accountId = UUID.randomUUID();
        accountService.deleteSuccess(account(accountId));

        for (Object mapper : List.of(sysAccountRoleMapper, sysAccountDeptMapper, sysDataPermissionMapper)) {
            ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
            verify((BaseMapper<?>) mapper).deleteByQuery(captor.capture());
            String sql = captor.getValue().toSQL();
            assertTrue(sql.contains("account_id"), mapper.getClass() + " 清理条件必须按 account_id: " + sql);
            assertTrue(sql.contains("account_id` = ") || sql.contains("account_id` IN"),
                    mapper.getClass() + " 单元素 IN 应等价为等号或 IN: " + sql);
            assertEquals(Set.of(accountId), bindValueSet(captor.getValue()),
                    "单条删除的条件值应恰好含该账户 id: " + sql);
            verify((BaseMapper<?>) mapper, times(1)).deleteByQuery(any(QueryWrapper.class));
        }
    }

    @Test
    void deleteRole_softDeletesRoleMenuRolePermissionAndAccountRole() {
        UUID roleId = UUID.randomUUID();
        roleService.deleteSuccess(role(roleId));

        for (Object mapper : List.of(sysRoleMenuMapper, sysRolePermissionMapper, sysAccountRoleMapper)) {
            ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
            verify((BaseMapper<?>) mapper).deleteByQuery(captor.capture());
            String sql = captor.getValue().toSQL();
            assertTrue(sql.contains("role_id"), mapper.getClass() + " 清理条件必须按 role_id: " + sql);
            assertTrue(sql.contains("role_id` = ") || sql.contains("role_id` IN"),
                    mapper.getClass() + " 单元素 IN 应等价为等号或 IN: " + sql);
            assertEquals(Set.of(roleId), bindValueSet(captor.getValue()),
                    "单条删除的条件值应恰好含该角色 id: " + sql);
            verify((BaseMapper<?>) mapper, times(1)).deleteByQuery(any(QueryWrapper.class));
        }
    }

    @Test
    void deleteMenu_softDeletesRoleMenuByMenuId() {
        UUID menuId = UUID.randomUUID();
        menuService.deleteSuccess(menu(menuId));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysRoleMenuMapper).deleteByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("menu_id"), sql);
        assertTrue(sql.contains("menu_id` = ") || sql.contains("menu_id` IN"), sql);
        assertEquals(Set.of(menuId), bindValueSet(captor.getValue()), sql);
        verify(sysRoleMenuMapper, times(1)).deleteByQuery(any(QueryWrapper.class));
        verify(sysRolePermissionMapper, never()).deleteByQuery(any(QueryWrapper.class));
    }

    @Test
    void deletePermission_softDeletesRolePermissionByPermissionId() {
        UUID permissionId = UUID.randomUUID();
        permissionService.deleteSuccess(permission(permissionId));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysRolePermissionMapper).deleteByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("permission_id"), sql);
        assertTrue(sql.contains("permission_id` = ") || sql.contains("permission_id` IN"), sql);
        assertEquals(Set.of(permissionId), bindValueSet(captor.getValue()), sql);
        verify(sysRolePermissionMapper, times(1)).deleteByQuery(any(QueryWrapper.class));
        verify(sysRoleMenuMapper, never()).deleteByQuery(any(QueryWrapper.class));
    }

    // ==================== 批量删除：每个关联表恰好 1 条 IN，覆盖全部 id ====================

    @Test
    void batchDeleteAccounts_softDeletesRelationsInOneQueryPerTable() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        accountService.batchDeleteSuccess(List.of(account(id1), account(id2)));

        assertOneInQueryContainingAllIds(sysAccountRoleMapper, "account_id", Set.of(id1, id2));
        assertOneInQueryContainingAllIds(sysAccountDeptMapper, "account_id", Set.of(id1, id2));
        assertOneInQueryContainingAllIds(sysDataPermissionMapper, "account_id", Set.of(id1, id2));
    }

    @Test
    void batchDeleteRoles_softDeletesRelationsInOneQueryPerTable() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        roleService.batchDeleteSuccess(List.of(role(id1), role(id2)));

        assertOneInQueryContainingAllIds(sysRoleMenuMapper, "role_id", Set.of(id1, id2));
        assertOneInQueryContainingAllIds(sysRolePermissionMapper, "role_id", Set.of(id1, id2));
        assertOneInQueryContainingAllIds(sysAccountRoleMapper, "role_id", Set.of(id1, id2));
    }

    @Test
    void batchDeleteMenus_softDeletesRoleMenuInOneQuery() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        menuService.batchDeleteSuccess(List.of(menu(id1), menu(id2)));

        assertOneInQueryContainingAllIds(sysRoleMenuMapper, "menu_id", Set.of(id1, id2));
    }

    @Test
    void batchDeletePermissions_softDeletesRolePermissionInOneQuery() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        permissionService.batchDeleteSuccess(List.of(permission(id1), permission(id2)));

        assertOneInQueryContainingAllIds(sysRolePermissionMapper, "permission_id", Set.of(id1, id2));
    }

    // ==================== 边界：null/空列表不触发任何清理 ====================

    @Test
    void nullOrEmptyEntities_doNotTouchAssociationMappers() {
        accountService.deleteSuccess(null);
        accountService.batchDeleteSuccess(List.of());
        accountService.batchDeleteSuccess(null);
        roleService.deleteSuccess(null);
        roleService.batchDeleteSuccess(List.of());
        roleService.batchDeleteSuccess(null);
        menuService.deleteSuccess(null);
        menuService.batchDeleteSuccess(List.of());
        menuService.batchDeleteSuccess(null);
        permissionService.deleteSuccess(null);
        permissionService.batchDeleteSuccess(List.of());
        permissionService.batchDeleteSuccess(null);

        verifyNoInteractions(sysAccountRoleMapper, sysAccountDeptMapper, sysDataPermissionMapper,
                sysRoleMenuMapper, sysRolePermissionMapper);
    }

    @Test
    void entityWithoutId_skipsCleanup() {
        accountService.deleteSuccess(new SysAccount());
        roleService.deleteSuccess(new SysRole());
        menuService.deleteSuccess(new SysMenu());
        permissionService.deleteSuccess(new SysPermission());

        verifyNoInteractions(sysAccountRoleMapper, sysAccountDeptMapper, sysDataPermissionMapper,
                sysRoleMenuMapper, sysRolePermissionMapper);
    }

    @Test
    void batchDelete_withNullEntityAndNullId_skipsThemAndKeepsValidIds() {
        UUID id = UUID.randomUUID();
        menuService.batchDeleteSuccess(Arrays.asList(menu(id), null, new SysMenu()));

        // 过滤 null 实体与 null id 后只剩 1 个 id：MyBatis-Flex 会把单元素 IN 等价优化为 =，
        // 因此这里只断言「恰好 1 条删除、条件列正确、值集恰好是该 id」。
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysRoleMenuMapper, times(1)).deleteByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("menu_id"), sql);
        assertEquals(Set.of(id), bindValueSet(captor.getValue()), sql);
    }

    @Test
    void batchDelete_withDuplicateIds_sendsSingleInQueryWithDistinctIds() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        accountService.batchDeleteSuccess(List.of(account(id1), account(id2), account(id1)));

        assertOneInQueryContainingAllIds(sysAccountRoleMapper, "account_id", Set.of(id1, id2));
        assertOneInQueryContainingAllIds(sysAccountDeptMapper, "account_id", Set.of(id1, id2));
        assertOneInQueryContainingAllIds(sysDataPermissionMapper, "account_id", Set.of(id1, id2));
    }

    // ==================== 数据权限：关联清理以内部查询身份执行 ====================

    @Test
    void relationCleanup_runsAsInternalQueryAndRestoresFlag() {
        // sys_account_dept / sys_data_permission 注册了数据权限维度表：
        // 非超管 deleteByQuery 会被注入 dataScope/owner 条件导致清理不全，
        // 因此清理必须在 SystemContext 内部查询身份下执行，结束后恢复原标记。
        AtomicBoolean internalDuringCleanup = new AtomicBoolean(false);
        org.mockito.Mockito.doAnswer(inv -> {
            internalDuringCleanup.set(com.ruanzh.context.SystemContext.isInternalQuery());
            return 0;
        }).when(sysAccountDeptMapper).deleteByQuery(any(QueryWrapper.class));

        assertFalse(com.ruanzh.context.SystemContext.isInternalQuery(), "前置：外部非内部查询身份");
        accountService.deleteSuccess(account(UUID.randomUUID()));

        assertTrue(internalDuringCleanup.get(), "关联清理期间必须是内部查询身份（绕过数据权限注入）");
        assertFalse(com.ruanzh.context.SystemContext.isInternalQuery(), "清理结束后内部标记必须恢复");
    }

    @Test
    void relationCleanup_batchAlsoRunsAsInternal() {
        AtomicBoolean internalDuringBatch = new AtomicBoolean(false);
        org.mockito.Mockito.doAnswer(inv -> {
            internalDuringBatch.set(com.ruanzh.context.SystemContext.isInternalQuery());
            return 0;
        }).when(sysAccountRoleMapper).deleteByQuery(any(QueryWrapper.class));

        accountService.batchDeleteSuccess(List.of(account(UUID.randomUUID()), account(UUID.randomUUID())));
        assertTrue(internalDuringBatch.get());
        assertFalse(com.ruanzh.context.SystemContext.isInternalQuery());
    }

    @Test
    void relationCleanup_roleAndMenuAndPermission_alsoRunAsInternal() {
        AtomicBoolean internalDuringRoleCleanup = new AtomicBoolean(false);
        org.mockito.Mockito.doAnswer(inv -> {
            internalDuringRoleCleanup.set(com.ruanzh.context.SystemContext.isInternalQuery());
            return 0;
        }).when(sysRoleMenuMapper).deleteByQuery(any(QueryWrapper.class));
        roleService.deleteSuccess(role(UUID.randomUUID()));
        assertTrue(internalDuringRoleCleanup.get());

        AtomicBoolean internalDuringMenuCleanup = new AtomicBoolean(false);
        org.mockito.Mockito.doAnswer(inv -> {
            internalDuringMenuCleanup.set(com.ruanzh.context.SystemContext.isInternalQuery());
            return 0;
        }).when(sysRoleMenuMapper).deleteByQuery(any(QueryWrapper.class));
        menuService.deleteSuccess(menu(UUID.randomUUID()));
        assertTrue(internalDuringMenuCleanup.get());

        AtomicBoolean internalDuringPermissionCleanup = new AtomicBoolean(false);
        org.mockito.Mockito.doAnswer(inv -> {
            internalDuringPermissionCleanup.set(com.ruanzh.context.SystemContext.isInternalQuery());
            return 0;
        }).when(sysRolePermissionMapper).deleteByQuery(any(QueryWrapper.class));
        permissionService.deleteSuccess(permission(UUID.randomUUID()));
        assertTrue(internalDuringPermissionCleanup.get());
    }

    // ==================== 辅助：断言「每个关联表恰好 1 条 IN 查询且含全部 id」 ====================

    private void assertOneInQueryContainingAllIds(BaseMapper<?> mapper,
                                                  String expectedColumn, Set<UUID> expectedIds) {
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper, times(1)).deleteByQuery(captor.capture());
        QueryWrapper wrapper = captor.getValue();
        String sql = wrapper.toSQL();
        assertTrue(sql.contains(expectedColumn), "清理条件必须按 " + expectedColumn + ": " + sql);
        assertTrue(sql.contains("IN"), "清理条件必须是 IN: " + sql);
        assertEquals(expectedIds, bindValueSet(wrapper), "IN 条件值集应为全部 id: " + sql);
    }

    /** 读取 QueryWrapper 的全部绑定参数（IN 列表展平后即为各 id）。 */
    private Set<Object> bindValueSet(QueryWrapper wrapper) {
        Object[] values = CPI.getValueArray(wrapper);
        return values == null ? Set.of() : Set.copyOf(Arrays.asList(values));
    }
}
