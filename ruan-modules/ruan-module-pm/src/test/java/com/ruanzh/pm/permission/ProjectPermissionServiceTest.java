package com.ruanzh.pm.permission;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ProjectPermissionService} 动态查项目权限 + 缓存失效 + 错误语义单测（Mockito，不连 DB）。
 *
 * <p>覆盖 PM 技术设计 §2.3：</p>
 * <ul>
 *     <li>查 pm_project_member → role_id → sys_role_permission → sys_permission（QueryWrapper + TableDef）；</li>
 *     <li>缓存 {@code (accountId, projectId) → Set<String>}：命中不回源；evict 后重新回源；</li>
 *     <li>evict 的 afterCommit 语义：事务同步激活时提交后才清；</li>
 *     <li>Redis/缓存故障 fail-closed：require 503、hasPermission false；</li>
 *     <li>错误语义：无成员/项目已删 → 404；是成员无权限码 → 403；未登录 → 401；</li>
 *     <li>owner 专属：role_code=project_owner 才通过（admin/管理码不算 owner）。</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectPermissionServiceTest {

    @Mock
    private PmProjectMapper pmProjectMapper;
    @Mock
    private PmProjectMemberMapper pmProjectMemberMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock
    private SysPermissionMapper sysPermissionMapper;

    private ConcurrentMapCacheManager cacheManager;
    private ProjectPermissionService service;

    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        cacheManager = new ConcurrentMapCacheManager(ProjectPermissionService.PERMISSION_CACHE_NAME);
        service = new ProjectPermissionService(pmProjectMapper, pmProjectMemberMapper, sysRoleMapper,
                sysRolePermissionMapper, sysPermissionMapper, cacheManager);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private void loginAs(UUID id) {
        LoginAccount account = new LoginAccount();
        account.setId(id);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    private static PmProjectMember member(UUID accountId, UUID projectId, UUID roleId) {
        PmProjectMember member = new PmProjectMember();
        member.setProjectId(projectId);
        member.setAccountId(accountId);
        member.setRoleId(roleId);
        return member;
    }

    private static SysRole role(UUID roleId, String scope, Integer status, String roleCode) {
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setScope(scope);
        role.setStatus(status);
        role.setRoleCode(roleCode);
        return role;
    }

    /** 布桩：成员 + 项目存在 + 有效项目角色 + 权限码集合。 */
    private void stubMemberWithCodes(String... codes) {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(accountId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_member"));
        stubRolePermissions(codes);
    }

    private void stubRolePermissions(String... codes) {
        List<SysRolePermission> relations = new ArrayList<>();
        List<SysPermission> permissions = new ArrayList<>();
        for (int i = 0; i < codes.length; i++) {
            UUID permissionId = UUID.randomUUID();
            SysRolePermission relation = new SysRolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionId);
            relations.add(relation);
            SysPermission permission = new SysPermission();
            permission.setId(permissionId);
            permission.setPermissionCode(codes[i]);
            permission.setStatus(1);
            permissions.add(permission);
        }
        when(sysRolePermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(relations);
        when(sysPermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(permissions);
    }

    // ==================== 1) 动态查：成员与权限码 ====================

    @Test
    void hasPermission_memberWithCode_true_memberWithoutCode_false() {
        stubMemberWithCodes("pm:task:create", "pm:task:read");
        assertTrue(service.hasPermission(accountId, projectId, "pm:task:create"), "有码 → true");
        assertFalse(service.hasPermission(accountId, projectId, "pm:task:delete"), "无码 → false");
        assertFalse(service.hasPermission(accountId, projectId, null), "null 码 → false");
        assertFalse(service.hasPermission(null, projectId, "pm:task:create"), "null 账户 → false");
    }

    @Test
    void hasPermission_nonMember_false() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        assertFalse(service.hasPermission(accountId, projectId, "pm:task:create"), "非成员 → false（0 行）");
    }

    @Test
    void permissionQuery_usesQueryWrapperOnAllTables_andChecksRoleScopeAndStatus() {
        stubMemberWithCodes("pm:task:read");
        assertTrue(service.hasPermission(accountId, projectId, "pm:task:read"));
        verify(pmProjectMemberMapper).selectOneByQuery(any(QueryWrapper.class));
        verify(pmProjectMapper).selectOneByQuery(any(QueryWrapper.class));
        verify(sysRoleMapper).selectOneById(roleId);
        verify(sysRolePermissionMapper).selectListByQuery(any(QueryWrapper.class));
        verify(sysPermissionMapper).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void disabledOrDeletedOrSystemScopeRole_yieldsEmptyCodes_failClosed() {
        // 账号停用/角色停用 → 无权限码（403），fail-closed
        for (SysRole badRole : new SysRole[]{
                role(roleId, "project", 0, "project_member"),
                role(roleId, "project", 1, "admin"),
                role(roleId, "system", 1, "project_member"),
                null}) {
            cacheManager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME).clear();
            when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                    .thenReturn(member(accountId, projectId, roleId));
            when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
            when(sysRoleMapper.selectOneById(roleId)).thenReturn(badRole);
            assertFalse(service.hasPermission(accountId, projectId, "pm:task:read"),
                    "失效/系统角色 → 空权限集合 fail-closed: " + (badRole == null ? "null" : badRole.getScope()));
        }
    }

    @Test
    void projectDeleted_notMember404() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(accountId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        loginAs(accountId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.require(projectId, "pm:task:read"));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode(), "项目已逻辑删 → 404");
    }

    // ==================== 2) require 错误语义 ====================

    @Test
    void require_nonMember_404() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        loginAs(accountId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.require(projectId, "pm:task:read"));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode(), "无成员 → 404");
    }

    @Test
    void require_memberWithoutCode_403() {
        stubMemberWithCodes("pm:task:read");
        loginAs(accountId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.require(projectId, "pm:task:delete"));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(), "是成员但无权限码 → 403");
    }

    @Test
    void require_memberWithCode_passes() {
        stubMemberWithCodes("pm:task:create");
        loginAs(accountId);
        service.require(projectId, "pm:task:create");
        verify(pmProjectMemberMapper).selectOneByQuery(any(QueryWrapper.class));
    }

    @Test
    void require_withoutLoginSnapshot_401() {
        LoginAccountContext.clear();
        BusinessException ex = assertThrows(BusinessException.class, () -> service.require(projectId, "pm:task:read"));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode(), "未登录/缺快照 → 401");
    }

    // ==================== 3) 缓存：命中 / 失效 ====================

    @Test
    void permissionsCache_hitSkipsDatabase_evictReloads() {
        stubMemberWithCodes("pm:task:read");
        loginAs(accountId);
        // 第一次：回源
        service.require(projectId, "pm:task:read");
        verify(pmProjectMemberMapper, times(1)).selectOneByQuery(any(QueryWrapper.class));
        // 第二次：命中缓存，不再回源
        service.require(projectId, "pm:task:read");
        verify(pmProjectMemberMapper, times(1)).selectOneByQuery(any(QueryWrapper.class));
        // 失效后：再次回源
        service.evict(accountId, projectId);
        service.require(projectId, "pm:task:read");
        verify(pmProjectMemberMapper, times(2)).selectOneByQuery(any(QueryWrapper.class));
    }

    @Test
    void permissionsCache_entryContainsCodes_andEvictRemovesIt() {
        stubMemberWithCodes("pm:task:read", "pm:task:edit");
        loginAs(accountId);
        Set<String> codes = service.permissionsOf(accountId, projectId);
        assertNotNull(codes);
        assertEquals(Set.of("pm:task:read", "pm:task:edit"), codes);
        Cache cache = cacheManager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME);
        assertNotNull(cache.get("" + accountId + ":" + projectId), "缓存条目 (accountId, projectId) 存在");

        service.evict(accountId, projectId);
        assertNull(cache.get("" + accountId + ":" + projectId), "evict 后缓存条目被清除");
    }

    @Test
    void evict_withinTransaction_runsOnlyAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        Cache cache = cacheManager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME);
        cache.put("" + accountId + ":" + projectId, new HashSet<>(Set.of("pm:task:read")));
        service.evict(accountId, projectId);
        assertNotNull(cache.get("" + accountId + ":" + projectId), "事务未提交前不 evict（不在提交前清）");
        List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
        assertEquals(1, syncs.size());
        syncs.get(0).afterCommit();
        assertNull(cache.get("" + accountId + ":" + projectId), "afterCommit 后 evict 生效");
    }

    @Test
    void evictByRole_listsMembersByRole_andEvictsTheirPairs() {
        UUID otherProject = UUID.randomUUID();
        UUID otherAccount = UUID.randomUUID();
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(member(accountId, projectId, roleId), member(otherAccount, otherProject, roleId)));
        Cache cache = cacheManager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME);
        cache.put(accountId + ":" + projectId, new HashSet<>(Set.of("pm:task:read")));
        cache.put(otherAccount + ":" + otherProject, new HashSet<>(Set.of("pm:task:read")));

        service.evictByRole(roleId);

        assertNull(cache.get(accountId + ":" + projectId), "按 role_id 反查受影响成员 evict 第一对");
        assertNull(cache.get(otherAccount + ":" + otherProject), "按 role_id 反查受影响成员 evict 第二对");
    }

    @Test
    void evictByAccount_andEvictByProject_evictRelatedPairs() {
        UUID otherProject = UUID.randomUUID();
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(member(accountId, projectId, roleId), member(accountId, otherProject, roleId)));
        Cache cache = cacheManager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME);
        cache.put(accountId + ":" + projectId, new HashSet<>(Set.of("pm:task:read")));
        cache.put(accountId + ":" + otherProject, new HashSet<>(Set.of("pm:task:read")));

        service.evictByAccount(accountId);
        assertNull(cache.get(accountId + ":" + projectId), "按账户 evict 其一");
        assertNull(cache.get(accountId + ":" + otherProject), "按账户 evict 其二");

        cache.put(accountId + ":" + projectId, new HashSet<>(Set.of("pm:task:read")));
        service.evictByProject(projectId);
        assertNull(cache.get(accountId + ":" + projectId), "按项目 evict");
    }

    // ==================== 4) Redis/缓存故障 fail-closed ====================

    @Test
    void cacheFailure_hasPermissionReturnsFalse_requireThrows503() {
        CacheManager broken = mock(CacheManager.class);
        when(broken.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME))
                .thenThrow(new IllegalStateException("redis down"));
        ProjectPermissionService failing = new ProjectPermissionService(pmProjectMapper, pmProjectMemberMapper,
                sysRoleMapper, sysRolePermissionMapper, sysPermissionMapper, broken);
        assertFalse(failing.hasPermission(accountId, projectId, "pm:task:read"), "缓存故障 hasPermission → false（fail-closed）");
        loginAs(accountId);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> failing.require(projectId, "pm:task:read"));
        assertEquals(503, ex.getCode(), "缓存故障 require → 503 fail-closed");
        verify(pmProjectMemberMapper, never()).selectOneByQuery(any(QueryWrapper.class));
    }

    @Test
    void cacheGetThrowing_failClosed() {
        CacheManager manager = mock(CacheManager.class);
        Cache cache = mock(Cache.class);
        when(manager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME)).thenReturn(cache);
        when(cache.get(any())).thenThrow(new IllegalStateException("redis read fail"));
        ProjectPermissionService failing = new ProjectPermissionService(pmProjectMapper, pmProjectMemberMapper,
                sysRoleMapper, sysRolePermissionMapper, sysPermissionMapper, manager);
        assertFalse(failing.hasPermission(accountId, projectId, "pm:task:read"), "缓存读异常 fail-closed");
        loginAs(accountId);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> failing.require(projectId, "pm:task:read"));
        assertEquals(503, ex.getCode());
    }

    @Test
    void missingCacheManager_failClosed() {
        ProjectPermissionService noCache = new ProjectPermissionService(pmProjectMapper, pmProjectMemberMapper,
                sysRoleMapper, sysRolePermissionMapper, sysPermissionMapper, null);
        assertFalse(noCache.hasPermission(accountId, projectId, "pm:task:read"));
        loginAs(accountId);
        assertEquals(503, assertThrows(BusinessException.class,
                () -> noCache.require(projectId, "pm:task:read")).getCode());
    }

    // ==================== 4.5) ③ pm:project:manage 持有者：可见数据 ≠ 项目内写权限/owner 专属 ====================

    @Test
    void manageHolder_notMember_cannotWriteProjectTask_404_andCannotDeleteProject() {
        // pm:project:manage 只放行方言数据可见性（PmProjectScopeProvider 返回 1=1），不是项目角色：
        // 不在项目成员表 → 项目内任务写 must 走 ProjectPermissionService（无成员 → 404）
        UUID managerId = UUID.randomUUID();
        loginAs(managerId);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException taskWrite = assertThrows(BusinessException.class,
                () -> service.require(projectId, "pm:task:edit"));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), taskWrite.getCode(), "管理码持有者不在成员表 → 任务写 404");
        BusinessException deleteProject = assertThrows(BusinessException.class,
                () -> service.requireProjectOwner(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), deleteProject.getCode(), "管理码持有者无成员记录 → 不可删项目");

        // 即便管理码持有者显式被加入项目但非 owner：删项目仍 403（仅 owner 可删）
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(managerId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_member"));
        BusinessException ownerOnly = assertThrows(BusinessException.class,
                () -> service.requireProjectOwner(projectId));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ownerOnly.getCode(), "非 owner（含管理码持有者）→ 删项目 403");
        assertFalse(service.hasPermission(managerId, projectId, "pm:task:delete"),
                "project_member 无 pm:task:delete：项目内任务写 403 数据依据");
        assertFalse(service.hasPermission(managerId, projectId, "pm:project:manage"),
                "项目管理码是系统域码，不在项目角色权限集合内（项目权限动态查只有项目域码）");
    }

    @Test
    void manageHolder_isNotOwner_byRoleCode_evenWithManagePermission() {
        // 系统域管理码不自动获得项目角色；owner 判定只看成员 role_code=project_owner
        UUID managerId = UUID.randomUUID();
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(managerId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_admin"));
        assertFalse(service.isProjectOwner(managerId, projectId), "project_admin 不是 owner");
    }

    // ==================== 5) owner 专属（role_code=project_owner） ====================

    @Test
    void isProjectOwner_onlyProjectOwnerRoleCode() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(accountId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_owner"));
        assertTrue(service.isProjectOwner(accountId, projectId), "project_owner → owner");

        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_admin"));
        assertFalse(service.isProjectOwner(accountId, projectId), "project_admin 不是 owner（不可删项目/转让）");

        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_member"));
        assertFalse(service.isProjectOwner(accountId, projectId), "project_member 不是 owner");
    }

    @Test
    void requireProjectOwner_nonOwner_403_nonMember_404() {
        loginAs(accountId);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(accountId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_admin"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.requireProjectOwner(projectId));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(), "非 owner（含 project_admin）→ 403");

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex2 = assertThrows(BusinessException.class, () -> service.requireProjectOwner(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex2.getCode(), "无成员 → 404");
    }

    @Test
    void requireProjectOwner_owner_passes() {
        loginAs(accountId);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(accountId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_owner"));
        service.requireProjectOwner(projectId);
        verify(sysRoleMapper).selectOneById(roleId);
    }

    @Test
    void roleCodeOf_effectiveRoleOnly() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(accountId, projectId, roleId));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 1, "project_admin"));
        assertEquals("project_admin", service.roleCodeOf(accountId, projectId));
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", 0, "project_admin"));
        assertNull(service.roleCodeOf(accountId, projectId), "角色停用 → 无角色编码");
    }

    @Test
    void currentPermissionsOf_withoutSnapshot_null() {
        LoginAccountContext.clear();
        assertNull(service.currentPermissionsOf(projectId));
    }

    @Test
    void currentPermissionsOf_withSnapshot_returnsCodes() {
        stubMemberWithCodes("pm:task:read");
        loginAs(accountId);
        Set<String> codes = service.currentPermissionsOf(projectId);
        assertNotNull(codes);
        assertTrue(codes.contains("pm:task:read"));
    }

    @Test
    void permissionService_evictAll_clearsAllPairs() {
        AtomicInteger calls = new AtomicInteger();
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            calls.incrementAndGet();
            return List.of(member(accountId, projectId, roleId));
        });
        Cache cache = cacheManager.getCache(ProjectPermissionService.PERMISSION_CACHE_NAME);
        cache.put(accountId + ":" + projectId, new HashSet<>(Set.of("pm:task:read")));
        service.evictAll();
        assertEquals(1, calls.get());
        assertNull(cache.get(accountId + ":" + projectId), "evictAll 清空全部成员对");
    }

    // ==================== 6) 阶段 2a：requireVisibleProject / hasSystemPermission ====================

    @Test
    void requireVisibleProject_memberOrAdmin_returnsProject_otherwise404() {
        PmProject project = new PmProject();
        project.setId(projectId);
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project);
        loginAs(accountId);
        assertEquals(projectId, service.requireVisibleProject(projectId).getId(), "可见项目返回实体（数据权限过滤后查询）");

        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.requireVisibleProject(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode(), "不可见/已删/非成员 → 404");
    }

    @Test
    void requireVisibleProject_withoutLogin401_nullProjectId400() {
        LoginAccountContext.clear();
        BusinessException ex401 = assertThrows(BusinessException.class, () -> service.requireVisibleProject(projectId));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex401.getCode(), "未登录/缺快照 → 401");

        loginAs(accountId);
        BusinessException ex400 = assertThrows(BusinessException.class, () -> service.requireVisibleProject(null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex400.getCode(), "项目ID为空 → 400");
    }

    @Test
    void hasSystemPermission_readsSnapshotPermissions_withSuperAdminAndWildcard() {
        LoginAccount manager = new LoginAccount();
        manager.setId(accountId);
        manager.setPermissions(new HashSet<>(Set.of("pm:project:manage")));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, manager));
        assertTrue(service.hasSystemPermission("pm:project:manage"), "权限集合含码 → true");
        assertFalse(service.hasSystemPermission("pm:project:create"), "不含的码 → false");
        assertFalse(service.hasSystemPermission(null), "null 码 → false");
        assertFalse(service.hasSystemPermission(" "), "空码 → false");

        LoginAccount superAdmin = new LoginAccount();
        superAdmin.setId(accountId);
        superAdmin.setSuperAdmin(true);
        superAdmin.setPermissions(new HashSet<>());
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, superAdmin));
        assertTrue(service.hasSystemPermission("pm:project:manage"), "superAdmin → true");

        LoginAccount wildcard = new LoginAccount();
        wildcard.setId(accountId);
        wildcard.setPermissions(new HashSet<>(Set.of("*")));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, wildcard));
        assertTrue(service.hasSystemPermission("pm:project:manage"), "通配 * → true");

        LoginAccountContext.clear();
        assertFalse(service.hasSystemPermission("pm:project:manage"), "未登录/缺快照 → false（fail-closed）");
        assertNull(service.currentAccountOrNull(), "currentAccountOrNull 未登录 → null");
    }

    @Test
    void currentAccountOrNull_returnsSnapshotAccount() {
        loginAs(accountId);
        LoginAccount account = service.currentAccountOrNull();
        assertNotNull(account);
        assertEquals(accountId, account.getId());
    }

    @Test
    void isEffectiveProjectRole_staticRule() {
        assertTrue(ProjectPermissionService.isEffectiveProjectRole(role(roleId, "project", 1, "x")), "scope=project & status=1");
        assertFalse(ProjectPermissionService.isEffectiveProjectRole(role(roleId, "project", 0, "x")), "停用 → false");
        assertFalse(ProjectPermissionService.isEffectiveProjectRole(role(roleId, "system", 1, "x")), "系统角色 → false");
        assertFalse(ProjectPermissionService.isEffectiveProjectRole(null), "null → false");
    }
}
