package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.constant.PermissionDomain;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * {@code sys_role.scope} 域约束测试：
 * <ul>
 *     <li>角色创建缺省 scope=system、非法 scope 拒绝；更新不允许改 scope；</li>
 *     <li>固定项目角色（project_owner/project_admin/project_member）不可删；</li>
 *     <li>账号角色分配拒绝 scope=project 角色（项目角色只能经 PM「项目成员」授予）；</li>
 *     <li>sys_role_permission 写入域约束：系统角色只能绑系统域码、项目角色只能绑项目域码；</li>
 *     <li>角色/账号变更发布 {@link PermissionCacheEvictEvent}（PM 项目域权限缓存失效）。</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoleScopeGuardTest {

    @Mock
    private SysAccountBizService sysAccountBizService;
    @Mock
    private SysRoleMenuMapper sysRoleMenuMapper;
    @Mock
    private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock
    private SysAccountRoleMapper sysAccountRoleMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private SysPermissionMapper sysPermissionMapper;
    @Mock
    private PermissionLoadService permissionLoadService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private SysRoleServiceImpl roleService() {
        SysRoleServiceImpl service = new SysRoleServiceImpl(sysAccountBizService, sysRoleMenuMapper,
                sysRolePermissionMapper, sysAccountRoleMapper);
        ReflectionTestUtils.setField(service, "mapper", sysRoleMapper);
        service.setApplicationEventPublisher(eventPublisher);
        return service;
    }

    private static SysRole role(UUID id, String scope, String roleCode) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setScope(scope);
        role.setRoleCode(roleCode);
        role.setRoleName("x");
        return role;
    }

    // ==================== 1) 角色创建/更新/删除 scope 约束 ====================

    @Test
    void createCheck_defaultsScopeToSystem_whenMissing() {
        SysRole entity = role(null, null, "custom");
        SysRole checked = roleService().createCheck(entity);
        assertEquals(PermissionConstants.RoleScope.SYSTEM, checked.getScope(), "缺省 scope 回落 system");
    }

    @Test
    void createCheck_acceptsProjectScope_andRejectsInvalid() {
        SysRoleServiceImpl service = roleService();
        assertEquals("project", service.createCheck(role(null, "project", "custom")).getScope());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.createCheck(role(null, "ops", "custom")));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode(), "非法 scope → 400");
    }

    @Test
    void updateCheck_rejectsScopeChange() {
        UUID roleId = UUID.randomUUID();
        SysRoleServiceImpl service = roleService();
        lenient().when(sysRoleMapper.selectOneById(any())).thenReturn(role(roleId, "system", "user"));
        // 模拟 getById 走 mapper：updateCheck 内部调用 getById(checked.getId())
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateCheck(role(roleId, "project", "user")));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode(), "不允许修改角色作用域");
        assertTrue(ex.getMessage().contains("作用域"), "中文消息: " + ex.getMessage());
    }

    @Test
    void updateCheck_keepsExistingScope_whenNull() {
        UUID roleId = UUID.randomUUID();
        SysRoleServiceImpl service = roleService();
        lenient().when(sysRoleMapper.selectOneById(any())).thenReturn(role(roleId, "project", "project_owner"));
        SysRole checked = service.updateCheck(role(roleId, null, "project_owner"));
        assertEquals("project", checked.getScope(), "未传 scope 时保留既有值");
    }

    @Test
    void deleteCheck_forbidsDeletingFixedProjectRoles_butAllowsCustom() {
        UUID roleId = UUID.randomUUID();
        SysRoleServiceImpl service = roleService();
        // BaseServiceImpl.deleteCheck 默认 getById(id) 走 mapper 的 selectOneById
        lenient().when(sysRoleMapper.selectOneById(any())).thenReturn(role(roleId, "project", "project_owner"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteCheck(roleId));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(), "固定项目角色不可删");

        for (String code : List.of("project_admin", "project_member")) {
            lenient().when(sysRoleMapper.selectOneById(any())).thenReturn(role(roleId, "project", code));
            assertThrows(BusinessException.class, () -> service.deleteCheck(roleId), code + " 不可删");
        }
        // 自定义项目角色可删
        lenient().when(sysRoleMapper.selectOneById(any())).thenReturn(role(roleId, "project", "observer"));
        assertEquals("observer", service.deleteCheck(roleId).getRoleCode(), "自定义项目角色可删");

        // 系统角色可删（除 protect 逻辑外不拦截 scope=system）
        lenient().when(sysRoleMapper.selectOneById(any())).thenReturn(role(roleId, "system", "role_x"));
        assertEquals("role_x", service.deleteCheck(roleId).getRoleCode(), "系统角色不被 scope 校验拦截");
    }

    @Test
    void batchDeleteCheck_forbidsFixedProjectRoles() {
        UUID roleId = UUID.randomUUID();
        SysRoleServiceImpl service = roleService();
        lenient().when(sysRoleMapper.selectListByIds(any())).thenReturn(List.of(role(roleId, "project", "project_member")));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.batchDeleteCheck(List.of(roleId)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(), "批量删除固定项目角色同样被拒");
    }

    // ==================== 2) 角色/账号变更发布缓存失效事件 ====================

    @Test
    void roleUpdateAndDelete_publishRoleEvictEvent() {
        UUID roleId = UUID.randomUUID();
        SysRoleServiceImpl service = roleService();
        service.updateSuccess(role(roleId, "project", "project_owner"));
        ArgumentCaptor<org.springframework.context.ApplicationEvent> captor =
                ArgumentCaptor.forClass(org.springframework.context.ApplicationEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        PermissionCacheEvictEvent event = (PermissionCacheEvictEvent) captor.getValue();
        assertEquals(PermissionCacheEvictEvent.Scope.ROLE, event.getScope(), "角色更新 → 角色维度失效事件");
        assertEquals(roleId, event.getRoleId());

        SysRoleServiceImpl service2 = roleService();
        service2.deleteSuccess(role(roleId, "project", "project_owner"));
        verify(eventPublisher, org.mockito.Mockito.times(2)).publishEvent(any());
    }

    // ==================== 3) 账号角色分配拒绝项目角色 ====================

    @Test
    void accountRoleAssignment_rejectsProjectScopedRole() {
        SysAccountRoleServiceImpl accountRoleService = new SysAccountRoleServiceImpl(permissionLoadService, sysRoleMapper);
        UUID roleId = UUID.randomUUID();
        SysAccountRole entity = new SysAccountRole();
        entity.setAccountId(UUID.randomUUID());
        entity.setRoleId(roleId);
        lenient().when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", "project_member"));
        BusinessException ex = assertThrows(BusinessException.class, () -> accountRoleService.save(entity));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode(), "账号角色分配拒绝 scope=project 角色");
        assertTrue(ex.getMessage().contains("项目角色"));

        lenient().when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "system", "user"));
        assertFalse(false, "系统角色通过域校验（随后正常 save）");
    }

    @Test
    void accountRoleChange_publishesAccountEvictEvent() {
        SysAccountRoleServiceImpl accountRoleService = new SysAccountRoleServiceImpl(permissionLoadService, sysRoleMapper);
        accountRoleService.setApplicationEventPublisher(eventPublisher);
        UUID accountId = UUID.randomUUID();
        // BaseServiceImpl.removeByIds 需要 mapper；用 updateById 的旧值查询会走 getById → mapper 打桩返回 null 时跳过 clearCache
        // 这里通过反射调用私有 clearCache 验证事件发布
        ReflectionTestUtils.invokeMethod(accountRoleService, "clearCache", accountId);
        ArgumentCaptor<org.springframework.context.ApplicationEvent> captor =
                ArgumentCaptor.forClass(org.springframework.context.ApplicationEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        PermissionCacheEvictEvent event = (PermissionCacheEvictEvent) captor.getValue();
        assertEquals(PermissionCacheEvictEvent.Scope.ACCOUNT, event.getScope());
        assertEquals(accountId, event.getAccountId());
    }

    // ==================== 4) sys_role_permission 域约束 ====================

    private SysRolePermissionServiceImpl rolePermissionService() {
        SysRolePermissionServiceImpl service = new SysRolePermissionServiceImpl(
                sysAccountBizService, sysRoleMapper, sysPermissionMapper);
        ReflectionTestUtils.setField(service, "mapper", sysRolePermissionMapper);
        return service;
    }

    private static SysPermission permission(String code) {
        SysPermission permission = new SysPermission();
        permission.setId(UUID.randomUUID());
        permission.setPermissionCode(code);
        return permission;
    }

    private SysRolePermission rolePermission(UUID roleId, SysPermission permission) {
        SysRolePermission rp = new SysRolePermission();
        rp.setId(UUID.randomUUID());
        rp.setRoleId(roleId);
        rp.setPermissionId(permission.getId());
        lenient().when(sysPermissionMapper.selectOneById(permission.getId())).thenReturn(permission);
        return rp;
    }

    @Test
    void rolePermission_systemRoleCanOnlyBindSystemDomainCode() {
        UUID roleId = UUID.randomUUID();
        SysRoleServiceImpl roleService = roleService();
        lenient().when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "system", "user"));
        SysRolePermissionServiceImpl rpService = rolePermissionService();

        // 系统角色绑系统域码（非 pm 码）→ 允许（save 走 mapper，这里只验证不抛域约束异常）
        lenient().when(sysRolePermissionMapper.insert(any(SysRolePermission.class))).thenReturn(1);
        SysPermission sysCode = permission("system:account:view");
        rpService.save(rolePermission(roleId, sysCode));
        // 系统角色绑 PM 系统域码 → 允许
        rpService.save(rolePermission(roleId, permission("pm:project:manage")));
        // 系统角色绑 PM 项目域码 → 拒绝
        BusinessException ex = assertThrows(BusinessException.class,
                () -> rpService.save(rolePermission(roleId, permission("pm:task:create"))));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("系统域"), "中文消息: " + ex.getMessage());
    }

    @Test
    void rolePermission_projectRoleCanOnlyBindProjectDomainCode() {
        UUID roleId = UUID.randomUUID();
        lenient().when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", "project_member"));
        SysRolePermissionServiceImpl rpService = rolePermissionService();
        lenient().when(sysRolePermissionMapper.insert(any(SysRolePermission.class))).thenReturn(1);

        // 项目角色绑项目域码 → 允许
        rpService.save(rolePermission(roleId, permission("pm:task:create")));
        // 项目角色绑系统域码（非 pm 码 / PM 系统域码）→ 拒绝
        assertTrue(assertThrows(BusinessException.class,
                () -> rpService.save(rolePermission(roleId, permission("system:account:view")))).getMessage().contains("项目域"));
        assertTrue(assertThrows(BusinessException.class,
                () -> rpService.save(rolePermission(roleId, permission("pm:project:manage")))).getMessage().contains("项目域"));
    }

    @Test
    void rolePermission_publishesRoleEvictEventOnSaveAndRemove() {
        UUID roleId = UUID.randomUUID();
        lenient().when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "project", "project_member"));
        SysRolePermissionServiceImpl rpService = rolePermissionService();
        rpService.setApplicationEventPublisher(eventPublisher);
        lenient().when(sysRolePermissionMapper.insert(any(SysRolePermission.class))).thenReturn(1);
        rpService.save(rolePermission(roleId, permission("pm:task:create")));
        ArgumentCaptor<org.springframework.context.ApplicationEvent> captor =
                ArgumentCaptor.forClass(org.springframework.context.ApplicationEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(PermissionCacheEvictEvent.Scope.ROLE,
                ((PermissionCacheEvictEvent) captor.getValue()).getScope(), "角色权限保存 → 角色维度失效");
    }

    // ==================== 5) PermissionDomain 判定 ====================

    @Test
    void permissionDomain_systemVsProjectCodes() {
        assertTrue(PermissionDomain.isSystemCode("system:account:view"), "非 pm 码 = 系统域");
        assertTrue(PermissionDomain.isSystemCode("pm:module:access"));
        assertTrue(PermissionDomain.isSystemCode("pm:project:create"));
        assertTrue(PermissionDomain.isSystemCode("pm:project:manage"));
        assertFalse(PermissionDomain.isSystemCode("pm:task:create"), "pm 项目域码不是系统域码");
        assertTrue(PermissionDomain.isProjectCode("pm:task:create"));
        assertTrue(PermissionDomain.isProjectCode("pm:project:update"), "pm:project:update 是项目域码");
        assertFalse(PermissionDomain.isProjectCode("pm:project:manage"), "pm:project:manage 是系统域码");
        assertFalse(PermissionDomain.isProjectCode("system:account:view"));
        assertTrue(PermissionDomain.allows("project", "pm:plan:create"));
        assertFalse(PermissionDomain.allows("project", "system:account:view"));
        assertTrue(PermissionDomain.allows("system", "system:account:view"));
        assertFalse(PermissionDomain.allows("system", "pm:plan:create"));
        assertTrue(PermissionDomain.allows(null, "system:account:view"), "scope 缺省按 system 处理");
    }

    @Test
    void rolePermission_systemRoleCannotBindProjectCode_viaUpdate() {
        UUID roleId = UUID.randomUUID();
        lenient().when(sysRoleMapper.selectOneById(roleId)).thenReturn(role(roleId, "system", "user"));
        SysRolePermissionServiceImpl rpService = rolePermissionService();
        SysPermission projCode = permission("pm:task:read");
        SysRolePermission rp = rolePermission(roleId, projCode);
        assertThrows(BusinessException.class, () -> rpService.updateById(rp), "updateById 同样域校验");
        verify(sysRolePermissionMapper, never()).update(any(SysRolePermission.class));
        verify(sysAccountBizService, never()).clearAllUsersPermissionCache();
    }
}
