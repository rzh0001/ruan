package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.PmTaskStateService;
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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 契约 5：{@code hasSystemPermission(pm:project:manage)} 绕过分支防绕过——
 * 只读 key 即使绑定超管账号，调「改项目设置 / 改状态字典」也必须 403，
 * 只有 key 允许集合含目标码且项目角色匹配时才可通过。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApiKeyBizServiceBypassGuardTest {

    @Mock private PmProjectMapper pmProjectMapper;
    @Mock private PmProjectMemberMapper pmProjectMemberMapper;
    @Mock private SysRoleMapper sysRoleMapper;
    @Mock private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock private SysPermissionMapper sysPermissionMapper;
    @Mock private PmTaskStateMapper pmTaskStateMapper;

    private ProjectPermissionService permissionService;
    private PmProjectBizService projectBizService;
    private PmTaskStateBizService taskStateBizService;
    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        permissionService = new ProjectPermissionService(pmProjectMapper, pmProjectMemberMapper, sysRoleMapper,
                sysRolePermissionMapper, sysPermissionMapper,
                new ConcurrentMapCacheManager(ProjectPermissionService.PERMISSION_CACHE_NAME));
        projectBizService = new PmProjectBizService(mock(PmProjectService.class), pmProjectMapper,
                mock(PmProjectMemberService.class), mock(PmTaskStateService.class), pmTaskStateMapper,
                sysRoleMapper, permissionService, mock(com.ruanzh.pm.dao.PmProjectMemberMapper.class),
                mock(com.ruanzh.pm.dao.PmTaskMapper.class));
        taskStateBizService = new PmTaskStateBizService(mock(PmTaskStateService.class),
                pmTaskStateMapper, permissionService);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private void bindReadOnlyKeyOnSuperAdminAccount() {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(true);
        account.setPermissions(Set.of("*"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("API_KEY_IDENTITY", new ApiKeyIdentity(
                UUID.randomUUID(), "pk_8f3a1b2c9d0e1f2a", accountId, account, Set.of(PmPermissionCodes.TASK_READ)));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private void bindKeyWithProjectUpdate() {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(false);
        account.setPermissions(Set.of(PmPermissionCodes.MODULE_ACCESS));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("API_KEY_IDENTITY", new ApiKeyIdentity(
                UUID.randomUUID(), "pk_8f3a1b2c9d0e1f2a", accountId, account, Set.of(PmPermissionCodes.PROJECT_UPDATE)));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private void stubProjectRoleUpdate() {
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
        role.setRoleCode("project_admin");
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role);
        SysRolePermission link = new SysRolePermission();
        link.setRoleId(roleId);
        link.setPermissionId(UUID.randomUUID());
        when(sysRolePermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(link));
        SysPermission permission = new SysPermission();
        permission.setId(link.getPermissionId());
        permission.setPermissionCode(PmPermissionCodes.PROJECT_UPDATE);
        permission.setStatus(1);
        when(sysPermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(permission));
    }

    @Test
    void readOnlyKeyOnSuperAdmin_cannotBypassViaSystemManageBranch() throws Exception {
        bindReadOnlyKeyOnSuperAdminAccount();
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> projectBizService.requireProjectUpdatePermission(projectId)).getStatus(),
                "只读 key 改项目设置必须 403（超管管理码分支不可穿透）");
        Method requireProjectUpdate = PmTaskStateBizService.class.getDeclaredMethod("requireProjectUpdate", UUID.class);
        requireProjectUpdate.setAccessible(true);
        java.lang.reflect.InvocationTargetException targetEx = assertThrows(
                java.lang.reflect.InvocationTargetException.class,
                () -> requireProjectUpdate.invoke(taskStateBizService, projectId));
        assertEquals(403, assertInstanceOf(ApiKeyAuthException.class, targetEx.getCause()).getStatus(),
                "只读 key 改状态字典必须 403（超管管理码分支不可穿透）");
    }

    @Test
    void keyWithProjectUpdate_passesProjectRoleCheck() throws Exception {
        bindKeyWithProjectUpdate();
        stubProjectRoleUpdate();
        projectBizService.requireProjectUpdatePermission(projectId);
        Method requireProjectUpdate = PmTaskStateBizService.class.getDeclaredMethod("requireProjectUpdate", UUID.class);
        requireProjectUpdate.setAccessible(true);
        requireProjectUpdate.invoke(taskStateBizService, projectId);
    }
}
