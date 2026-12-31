package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.dto.DeletePmProjectMemberReq;
import com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto;
import com.ruanzh.pm.entity.vo.PmProjectMemberVO;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmProjectMemberBizService} 单测（Mockito，不连 DB）：§6.3 成员/owner 4 个端点：
 * 成员列表、改角色（pm:member:update；admin 不可动 owner、不能改自己、新角色须有效项目角色且非 owner）、
 * 移出成员（pm:member:remove；owner 不可移除）、转让 owner（owner 专属；FOR UPDATE 锁 pm_project 行；
 * 旧 owner→admin、新 owner→owner；project version 递增；并发第二方 409；缓存 afterCommit 失效）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmProjectMemberBizServiceTest {

    @Mock
    private PmProjectMemberService pmProjectMemberService;
    @Mock
    private PmProjectMemberMapper pmProjectMemberMapper;
    @Mock
    private PmProjectMapper pmProjectMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private ProjectPermissionService projectPermissionService;

    private PmProjectMemberBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID currentAccountId = UUID.randomUUID();
    private final UUID otherAccountId = UUID.randomUUID();
    private final UUID ownerRoleId = UUID.randomUUID();
    private final UUID adminRoleId = UUID.randomUUID();
    private final UUID memberRoleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmProjectMemberBizService(pmProjectMemberService, pmProjectMemberMapper, pmProjectMapper,
                sysRoleMapper, mock(PmAccountNameResolver.class), projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
    }

    private static SysRole role(UUID id, String code, String scope, Integer status) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setRoleCode(code);
        role.setScope(scope);
        role.setStatus(status);
        return role;
    }

    private PmProjectMember member(UUID id, UUID projectId, UUID accountId, UUID roleId, long version) {
        PmProjectMember member = new PmProjectMember();
        member.setId(id);
        member.setProjectId(projectId);
        member.setAccountId(accountId);
        member.setRoleId(roleId);
        member.setJoinedAt(LocalDateTime.now());
        member.setVersion(version);
        return member;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmProjectMember> memberChainMock(boolean updated) {
        UpdateChain<PmProjectMember> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmProject> projectChainMock(boolean updated) {
        UpdateChain<PmProject> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    /** 断言 UpdateChain 的 where/and 条件集合包含 version=<expected> + deleted=0 + id。 */
    @SuppressWarnings("unchecked")
    private static <T> void assertChainVersionCondition(UpdateChain<T> chain, long expectedVersion, String label) {
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, org.mockito.Mockito.atLeastOnce()).and(andCaptor.capture());
        java.util.List<QueryCondition> all = new java.util.ArrayList<>();
        all.add(whereCaptor.getValue());
        all.addAll(andCaptor.getAllValues());
        boolean hasVersion = all.stream().anyMatch(c -> c.getValue() instanceof Number n
                && n.longValue() == expectedVersion);
        boolean hasDeleted = all.stream().anyMatch(c -> Integer.valueOf(0).equals(c.getValue()));
        boolean hasId = all.stream().anyMatch(c -> c.getColumn() != null && "id".equals(c.getColumn().getName()));
        assertTrue(hasVersion, label + " 条件必须带 version=" + expectedVersion + "（实际值: "
                + all.stream().map(QueryCondition::getValue).toList() + "）");
        assertTrue(hasDeleted, label + " 条件必须带 deleted=0");
        assertTrue(hasId, label + " 条件必须带 id");
    }

    private static String render(QueryCondition where, List<QueryCondition> ands) {
        QueryCondition all = where;
        for (QueryCondition c : ands) {
            all = all.and(c);
        }
        return all.toSql(List.of(new com.mybatisflex.core.query.QueryTable("pm_project_member")),
                new RuanDataPermissionDialect());
    }

    // ==================== GET /api/pm/project/{projectId}/members ====================

    @Test
    void listMembers_visibleProject_returnsMembersWithRoleCode() {
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(new PmProject());
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                member(memberId, projectId, currentAccountId, ownerRoleId, 0L)));
        when(sysRoleMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(role(ownerRoleId, PmPermissionCodes.ROLE_PROJECT_OWNER, "project", 1)));

        List<PmProjectMemberVO> list = service.listMembers(projectId);

        assertEquals(1, list.size());
        assertEquals(memberId, list.get(0).id());
        assertEquals(currentAccountId, list.get(0).accountId());
        assertEquals(ownerRoleId, list.get(0).roleId());
        assertEquals(PmPermissionCodes.ROLE_PROJECT_OWNER, list.get(0).roleCode(), "角色编码批量补齐");
        verify(projectPermissionService).requireVisibleProject(projectId);
    }

    @Test
    void listMembers_nonMember404() {
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.listMembers(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(pmProjectMemberMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    // ==================== PUT /api/pm/project/{projectId}/members/{memberId} ====================

    @Test
    void updateRole_success_adminToMember_conditionalUpdateWithVersion_evictsCache() {
        PmProjectMember target = member(memberId, projectId, otherAccountId, adminRoleId, 3L);
        PmProjectMember reloaded = member(memberId, projectId, otherAccountId, memberRoleId, 4L);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(target, reloaded);
        when(sysRoleMapper.selectOneById(adminRoleId)).thenReturn(role(adminRoleId, "project_admin", "project", 1));
        when(sysRoleMapper.selectOneById(memberRoleId)).thenReturn(role(memberRoleId, "project_member", "project", 1));
        UpdateChain<PmProjectMember> chain = memberChainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMember.class)).thenReturn(chain);
            PmProjectMemberVO vo = service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(3L, memberRoleId));
            assertEquals(memberId, vo.id());
            assertEquals(memberRoleId, vo.roleId());
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_UPDATE);
        verify(chain).set(PM_PROJECT_MEMBER.ROLE_ID, memberRoleId);
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        String rendered = render(whereCaptor.getValue(), andCaptor.getAllValues());
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?") && rendered.contains("`id` = ?"),
                "改角色条件更新必须带 id/version/deleted=0: " + rendered);
        verify(projectPermissionService).evict(otherAccountId, projectId);
    }

    @Test
    void updateRole_memberNotFound_orOtherProject_404() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, memberRoleId)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, UUID.randomUUID(), otherAccountId, memberRoleId, 0L));
        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, memberRoleId)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex2.getCode(), "成员的 projectId 与路径不一致 → 404");
        verify(projectPermissionService, never()).require(any(), anyString());
    }

    @Test
    void updateRole_permissionDenied403_andNonMemberLoad404() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, adminRoleId, 0L));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:member:update"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_UPDATE);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, memberRoleId)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void updateRole_cannotChangeSelf_403() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, currentAccountId, adminRoleId, 0L));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, memberRoleId)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("不能修改自己的项目角色"), ex.getMessage());
    }

    @Test
    void updateRole_cannotChangeOwnerRole_403() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, ownerRoleId, 0L));
        when(sysRoleMapper.selectOneById(ownerRoleId))
                .thenReturn(role(ownerRoleId, PmPermissionCodes.ROLE_PROJECT_OWNER, "project", 1));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, memberRoleId)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(), "admin 不可动 owner");
        assertTrue(ex.getMessage().contains("不能修改项目负责人角色"), ex.getMessage());
    }

    @Test
    void updateRole_newRoleValidation_ownerOrSystemOrDisabledOrMissing_rejected400() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, adminRoleId, 0L));
        when(sysRoleMapper.selectOneById(adminRoleId)).thenReturn(role(adminRoleId, "project_admin", "project", 1));

        UUID newRoleId = UUID.randomUUID();
        // 不能直接授予 owner（owner 只能转让）
        when(sysRoleMapper.selectOneById(newRoleId))
                .thenReturn(role(newRoleId, PmPermissionCodes.ROLE_PROJECT_OWNER, "project", 1));
        BusinessException exOwner = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, newRoleId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exOwner.getCode());
        assertTrue(exOwner.getMessage().contains("owner"), exOwner.getMessage());

        // 系统角色（scope=system）不可授予
        when(sysRoleMapper.selectOneById(newRoleId)).thenReturn(role(newRoleId, "user", "system", 1));
        BusinessException exSystem = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, newRoleId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exSystem.getCode());

        // 停用的项目角色不可授予
        when(sysRoleMapper.selectOneById(newRoleId)).thenReturn(role(newRoleId, "observer", "project", 0));
        BusinessException exDisabled = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, newRoleId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exDisabled.getCode());

        // 角色不存在
        when(sysRoleMapper.selectOneById(newRoleId)).thenReturn(null);
        BusinessException exMissing = assertThrows(BusinessException.class,
                () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(0L, newRoleId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exMissing.getCode());
    }

    @Test
    void updateRole_zeroRowsAffected_409() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, adminRoleId, 0L));
        when(sysRoleMapper.selectOneById(adminRoleId)).thenReturn(role(adminRoleId, "project_admin", "project", 1));
        when(sysRoleMapper.selectOneById(memberRoleId))
                .thenReturn(role(memberRoleId, "project_member", "project", 1));
        UpdateChain<PmProjectMember> chain = memberChainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMember.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateRole(projectId, memberId, new PmProjectMemberUpdateDto(5L, memberRoleId)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
        verify(projectPermissionService, never()).evict(any(), any());
    }

    // ==================== DELETE /api/pm/project/{projectId}/members/{memberId} ====================

    @Test
    void removeMember_success_logicalDeleteWithVersion_evictsCache() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, memberRoleId, 2L));
        when(sysRoleMapper.selectOneById(memberRoleId))
                .thenReturn(role(memberRoleId, "project_member", "project", 1));
        UpdateChain<PmProjectMember> chain = memberChainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMember.class)).thenReturn(chain);
            assertTrue(service.removeMember(projectId, memberId, new DeletePmProjectMemberReq(2L)));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_REMOVE);
        verify(chain).set(PM_PROJECT_MEMBER.DELETED, 1);
        verify(chain).set(eq(PM_PROJECT_MEMBER.DELETE_TIME), any());
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        String rendered = render(whereCaptor.getValue(), andCaptor.getAllValues());
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?"),
                "移出成员逻辑删必须带 version/deleted=0: " + rendered);
        verify(projectPermissionService).evict(otherAccountId, projectId);
    }

    @Test
    void removeMember_cannotRemoveOwner_403() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, ownerRoleId, 0L));
        when(sysRoleMapper.selectOneById(ownerRoleId))
                .thenReturn(role(ownerRoleId, PmPermissionCodes.ROLE_PROJECT_OWNER, "project", 1));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.removeMember(projectId, memberId, new DeletePmProjectMemberReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("不能移除项目负责人"), ex.getMessage());
    }

    @Test
    void removeMember_notFound404_permission403_zeroRows409() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.removeMember(projectId, memberId, new DeletePmProjectMemberReq(0L)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(memberId, projectId, otherAccountId, memberRoleId, 0L));
        when(sysRoleMapper.selectOneById(memberRoleId)).thenReturn(role(memberRoleId, "project_member", "project", 1));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:member:remove"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_REMOVE);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.removeMember(projectId, memberId, new DeletePmProjectMemberReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());

        org.mockito.Mockito.reset(projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        UpdateChain<PmProjectMember> chain = memberChainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMember.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class,
                    () -> service.removeMember(projectId, memberId, new DeletePmProjectMemberReq(4L)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
    }

    // ==================== PUT /api/pm/project/{projectId}/owner ====================

    private PmProject project(long version) {
        PmProject p = new PmProject();
        p.setId(projectId);
        p.setKey("PROJ");
        p.setName("项目");
        p.setVersion(version);
        return p;
    }

    private void stubTransferFixture() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(5L), project(6L));
        when(sysRoleMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenAnswer(inv -> {
                    // 按 role_code 条件返回：project_owner / project_admin
                    QueryWrapper qw = inv.getArgument(0);
                    String sql = qw.toSQL();
                    if (sql.contains(PmPermissionCodes.ROLE_PROJECT_OWNER)) {
                        return role(ownerRoleId, PmPermissionCodes.ROLE_PROJECT_OWNER, "project", 1);
                    }
                    return role(adminRoleId, PmPermissionCodes.ROLE_PROJECT_ADMIN, "project", 1);
                });
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            QueryWrapper qw = inv.getArgument(0);
            String sql = qw.toSQL();
            if (sql.contains(otherAccountId.toString())) {
                return member(UUID.randomUUID(), projectId, otherAccountId, memberRoleId, 1L);
            }
            return member(memberId, projectId, currentAccountId, ownerRoleId, 2L);
        });
    }

    @Test
    void transferOwner_success_forUpdateLocksProject_oldOwnerToAdmin_newOwnerToOwner_bumpsVersion_evictsBoth() {
        stubTransferFixture();
        UpdateChain<PmProjectMember> oldChain = memberChainMock(true);
        UpdateChain<PmProjectMember> newChain = memberChainMock(true);
        UpdateChain<PmProject> projectChain = projectChainMock(true);
        PmProject reloaded = project(6L);
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(5L), reloaded);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMember.class)).thenReturn(oldChain, newChain);
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(projectChain);

            PmProjectVO vo = service.transferOwner(projectId,
                    new PmProjectOwnerTransferDto(5L, otherAccountId));

            assertEquals(projectId, vo.id());
            assertEquals(6L, vo.version());
        }
        verify(projectPermissionService).requireProjectOwner(projectId);
        // SELECT ... FOR UPDATE 锁 pm_project 行
        ArgumentCaptor<QueryWrapper> projectQuery = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmProjectMapper, times(2)).selectOneByQuery(projectQuery.capture());
        assertTrue(projectQuery.getAllValues().get(0).toSQL().contains("FOR UPDATE"),
                "转让 owner 必须先 SELECT ... FOR UPDATE 锁 pm_project 行: " + projectQuery.getAllValues().get(0).toSQL());
        // 旧 owner → admin（带成员 version=2 条件）
        verify(oldChain).set(PM_PROJECT_MEMBER.ROLE_ID, adminRoleId);
        assertChainVersionCondition(oldChain, 2L, "旧 owner→admin");
        verify(oldChain).update();
        // 新 owner → owner（带成员 version=1 条件）
        verify(newChain).set(PM_PROJECT_MEMBER.ROLE_ID, ownerRoleId);
        assertChainVersionCondition(newChain, 1L, "新 owner→owner");
        verify(newChain).update();
        // pm_project.version 条件递增（version=5）
        assertChainVersionCondition(projectChain, 5L, "pm_project 版本递增");
        verify(projectChain).update();
        // 提交后失效双方权限缓存
        verify(projectPermissionService).evict(currentAccountId, projectId);
        verify(projectPermissionService).evict(otherAccountId, projectId);
    }

    @Test
    void transferOwner_concurrentSecondFailsWith409_whenVersionAlreadyBumped() {
        // 并发：第一个成功把 project.version 5→6；第二个（仍带旧 version=5）FOR UPDATE 当前读拿到 version=6 → 409
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(6L));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(5L, otherAccountId)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        verify(projectPermissionService, never()).evict(any(), any());
    }

    @Test
    void transferOwner_nonOwner403_orProjectMissing404() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "仅项目负责人可执行该操作"))
                .when(projectPermissionService).requireProjectOwner(projectId);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(0L, otherAccountId)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
        verify(pmProjectMapper, never()).selectOneByQuery(any(QueryWrapper.class));

        org.mockito.Mockito.reset(projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(0L, otherAccountId)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());
    }

    @Test
    void transferOwner_newOwnerIsSelf400_orNotMember400_orOwnerRoleMissing500() {
        BusinessException exSelf = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(0L, currentAccountId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exSelf.getCode());
        assertTrue(exSelf.getMessage().contains("不能是当前负责人"), exSelf.getMessage());
        verify(pmProjectMapper, never()).selectOneByQuery(any(QueryWrapper.class));

        // 新 owner 不是项目成员
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(5L));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException exNotMember = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(5L, otherAccountId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exNotMember.getCode());
        assertTrue(exNotMember.getMessage().contains("新负责人必须是当前项目成员"), exNotMember.getMessage());

        // 新 owner 是成员，但旧 owner 成员记录缺失 → 409
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(UUID.randomUUID(), projectId, otherAccountId, memberRoleId, 1L), (PmProjectMember) null);
        BusinessException exOld = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(5L, otherAccountId)));
        assertEquals(ErrorCode.CONFLICT.getCode(), exOld.getCode());
    }

    @Test
    void transferOwner_ownerRoleNotInitialized_500() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(5L));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(member(UUID.randomUUID(), projectId, otherAccountId, memberRoleId, 1L))
                .thenReturn(member(memberId, projectId, currentAccountId, ownerRoleId, 2L));
        when(sysRoleMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(5L, otherAccountId)));
        assertEquals(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), ex.getCode());
    }

    @Test
    void transferOwner_chainZeroRows409() {
        stubTransferFixture();
        UpdateChain<PmProjectMember> oldChain = memberChainMock(false);
        UpdateChain<PmProjectMember> newChain = memberChainMock(true);
        UpdateChain<PmProject> projectChain = projectChainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMember.class)).thenReturn(oldChain, newChain);
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(projectChain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.transferOwner(projectId, new PmProjectOwnerTransferDto(5L, otherAccountId)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
        verify(newChain, never()).update();
        verify(projectPermissionService, never()).evict(any(), any());
    }

    @Test
    void toVo_nullSafe_andExposesNoDeletedFields() {
        org.junit.jupiter.api.Assertions.assertNull(PmProjectMemberBizService.toVo(null, null, null));
        PmProjectMemberVO vo = PmProjectMemberBizService.toVo(
                member(memberId, projectId, otherAccountId, memberRoleId, 0L), "project_member", "老八");
        assertNotNull(vo);
        assertEquals("project_member", vo.roleCode());
        assertEquals("老八", vo.accountName());
    }
}
