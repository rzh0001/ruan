package com.ruanzh.pm.permission;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 契约 5/6：Service 层 API Key 防绕过（owner 专属动作、系统域绕过分支、项目域收窄）：
 * <ul>
 *     <li>{@code ProjectPermissionService.require/hasPermission} 先判
 *         {@code code ∈ key.allowedPermissionCodes}，再判账号项目角色（跨项目并集上限 ∩ 单项目角色权限）；</li>
 *     <li>{@code requireProjectOwner}（删项目/转让 owner）契约锁定要求 {@code pm:project:update} 在 key 允许集合内；</li>
 *     <li>{@code hasSystemPermission(pm:project:manage)} 对 API Key 请求不允许超管 {@code "*"} 穿透；</li>
 *     <li>缺 {@code LoginAccountContext.Snapshot} 或 {@code ApiKeyIdentity} 一律 403 fail-closed。</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApiKeyServiceLayerGuardContractTest {

    @Mock private PmProjectMapper pmProjectMapper;
    @Mock private PmProjectMemberMapper pmProjectMemberMapper;
    @Mock private SysRoleMapper sysRoleMapper;
    @Mock private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock private SysPermissionMapper sysPermissionMapper;

    private ProjectPermissionService service;
    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();
    private final UUID permissionId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ProjectPermissionService(pmProjectMapper, pmProjectMemberMapper, sysRoleMapper,
                sysRolePermissionMapper, sysPermissionMapper,
                new ConcurrentMapCacheManager(ProjectPermissionService.PERMISSION_CACHE_NAME));
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private void bindApiKeyRequest(String... allowedCodes) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(true);
        account.setPermissions(Set.of("*"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("API_KEY_IDENTITY", new ApiKeyIdentity(
                UUID.randomUUID(), "pk_8f3a1b2c9d0e1f2a", accountId, account, Set.of(allowedCodes)));
        request.setAttribute("AUTH_TYPE", "apikey");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private void stubProjectRole(String roleCode, String... codes) {
        PmProjectMember member = new PmProjectMember();
        member.setAccountId(accountId);
        member.setProjectId(projectId);
        member.setRoleId(roleId);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(member);
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setScope("project");
        role.setStatus(1);
        role.setRoleCode(roleCode);
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role);
        SysRolePermission link = new SysRolePermission();
        link.setRoleId(roleId);
        link.setPermissionId(permissionId);
        when(sysRolePermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(link));
        List<SysPermission> permissions = new java.util.ArrayList<>();
        for (String code : codes) {
            SysPermission permission = new SysPermission();
            permission.setId(permissionId);
            permission.setPermissionCode(code);
            permission.setStatus(1);
            permissions.add(permission);
        }
        when(sysPermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(permissions);
    }

    @Test
    void require_keyAllowedCodesCheckedFirst_thenProjectRoleIntersection() {
        // 账户项目角色同时持有 TASK_READ + TASK_CREATE，但 key 只允许 TASK_READ
        stubProjectRole("project_admin", PmPermissionCodes.TASK_READ, PmPermissionCodes.TASK_CREATE);
        bindApiKeyRequest(PmPermissionCodes.TASK_READ);
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.require(projectId, PmPermissionCodes.TASK_CREATE)).getStatus(),
                "key 侧先判：项目角色有码但 key 未允许仍 403");
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.hasPermission(accountId, projectId, PmPermissionCodes.TASK_CREATE)).getStatus(),
                "hasPermission 同样先判 key 侧（403 fail-closed）");
        service.require(projectId, PmPermissionCodes.TASK_READ);

        // 跨项目并集上限含 TASK_CREATE，但当前单项目角色只有 TASK_READ → 交集仍拒绝
        bindApiKeyRequest(PmPermissionCodes.TASK_READ, PmPermissionCodes.TASK_CREATE);
        stubProjectRole("project_member", PmPermissionCodes.TASK_READ);
        // 清掉上一轮缓存（同一 accountId:projectId）
        service.evict(accountId, projectId);
        service.require(projectId, PmPermissionCodes.TASK_READ);
        com.ruanzh.web.exception.BusinessException projectDenied = assertThrows(
                com.ruanzh.web.exception.BusinessException.class,
                () -> service.require(projectId, PmPermissionCodes.TASK_CREATE),
                "key 允许但该单项目角色无 pm:task:create → 仍 403（并集上限不提权）");
        assertEquals(403, projectDenied.getCode());
    }

    @Test
    void requireProjectOwner_contractLockedToProjectUpdate() {
        stubProjectRole("project_owner", PmPermissionCodes.PROJECT_UPDATE, PmPermissionCodes.TASK_READ);
        // 只读 key（含 pm:task:read）不得执行 owner 专属删项目/转让 owner
        bindApiKeyRequest(PmPermissionCodes.TASK_READ);
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.requireProjectOwner(projectId)).getStatus());
        // 含契约锁定码 pm:project:update + owner 角色 → 放行
        bindApiKeyRequest(PmPermissionCodes.PROJECT_UPDATE, PmPermissionCodes.TASK_READ);
        service.requireProjectOwner(projectId);
    }

    @Test
    void hasSystemPermission_apiKeyCannotPenetrateSuperAdminWildcard() {
        bindApiKeyRequest(PmPermissionCodes.TASK_READ);
        assertFalse(service.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE),
                "超管账号 + 只读 key → 系统域绕过码不可穿透");
        // 仅当 key 显式允许该管理码时才为真（该码不在 35 个可达码内，故 API Key 实际不可用此绕过分支）
        bindApiKeyRequest(PmPermissionCodes.PROJECT_MANAGE);
        org.junit.jupiter.api.Assertions.assertTrue(service.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE));
    }

    @Test
    void missingSnapshotOrIdentity_failClosed403() {
        // 有 ApiKeyIdentity、缺 LoginAccountContext.Snapshot
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("API_KEY_IDENTITY", new ApiKeyIdentity(
                UUID.randomUUID(), "pk_8f3a1b2c9d0e1f2a", accountId, account, Set.of(PmPermissionCodes.TASK_READ)));
        request.setAttribute("AUTH_TYPE", "apikey");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        LoginAccountContext.clear();
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.require(projectId, PmPermissionCodes.TASK_READ)).getStatus());
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.hasPermission(accountId, projectId, PmPermissionCodes.TASK_READ)).getStatus());

        // 有 Snapshot、缺 ApiKeyIdentity
        bindApiKeyRequest(PmPermissionCodes.TASK_READ);
        ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes())
                .getRequest().removeAttribute("API_KEY_IDENTITY");
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.require(projectId, PmPermissionCodes.TASK_READ)).getStatus());
    }

    @Test
    void requireApiKeyProjectRead_requiresProjectIdAndReadCode_webUnaffected() {
        stubProjectRole("project_member", PmPermissionCodes.TASK_READ, PmPermissionCodes.BADCASE_READ);
        bindApiKeyRequest(PmPermissionCodes.MODULE_ACCESS);
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.requireApiKeyProjectRead(projectId, PmPermissionCodes.BADCASE_READ)).getStatus(),
                "只勾 pm:module:access 的 key 读 Bad Case 须 403");
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.requireApiKeyProjectRead(null, PmPermissionCodes.BADCASE_READ)).getStatus(),
                "API Key 不传 projectId 须 403");
        bindApiKeyRequest(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.BADCASE_READ);
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> service.requireApiKeyProjectRead(null, PmPermissionCodes.BADCASE_READ)).getStatus(),
                "即使勾了读码，API Key 不传 projectId 仍须 403");
        service.requireApiKeyProjectRead(projectId, PmPermissionCodes.BADCASE_READ);

        // web 请求直接放行（维持原有数据权限过滤行为）
        RequestContextHolder.resetRequestAttributes();
        service.requireApiKeyProjectRead(null, PmPermissionCodes.BADCASE_READ);
    }

    @Test
    void requireAnyApiKeyPermission_requiresAtLeastOneAllowedCode_webUnaffected() {
        bindApiKeyRequest(PmPermissionCodes.MODULE_ACCESS);
        assertEquals(403, assertThrows(ApiKeyAuthException.class, () -> service.requireAnyApiKeyPermission(
                PmPermissionCodes.MEMBER_INVITE, PmPermissionCodes.MEMBER_UPDATE)).getStatus());
        assertEquals(403, assertThrows(ApiKeyAuthException.class, () -> service.requireAnyApiKeyPermission())
                .getStatus());
        bindApiKeyRequest("*");
        assertEquals(403, assertThrows(ApiKeyAuthException.class, () -> service.requireAnyApiKeyPermission(
                PmPermissionCodes.MEMBER_INVITE)).getStatus(), "超管 * 不穿透 key 侧上限");

        bindApiKeyRequest(PmPermissionCodes.MEMBER_INVITE);
        service.requireAnyApiKeyPermission(PmPermissionCodes.MEMBER_INVITE, PmPermissionCodes.MEMBER_UPDATE);
        bindApiKeyRequest(PmPermissionCodes.MEMBER_UPDATE);
        service.requireAnyApiKeyPermission(PmPermissionCodes.MEMBER_INVITE, PmPermissionCodes.MEMBER_UPDATE);

        RequestContextHolder.resetRequestAttributes();
        service.requireAnyApiKeyPermission(PmPermissionCodes.MEMBER_INVITE);
    }

    @Test
    void requireAnyApiKeyPermission_missingIdentity_failClosed403() {
        bindApiKeyRequest(PmPermissionCodes.MEMBER_INVITE);
        ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes())
                .getRequest().removeAttribute("API_KEY_IDENTITY");
        assertEquals(403, assertThrows(ApiKeyAuthException.class, () -> service.requireAnyApiKeyPermission(
                PmPermissionCodes.MEMBER_INVITE)).getStatus(), "AUTH_TYPE=apikey 但缺 ApiKeyIdentity 必须 403 fail-closed");
    }
}
