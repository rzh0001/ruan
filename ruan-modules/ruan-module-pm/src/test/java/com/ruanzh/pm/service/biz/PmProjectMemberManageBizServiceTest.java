package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.context.SystemContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberManageMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmProjectMemberManage;
import com.ruanzh.pm.entity.dto.PmInviteCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestDecisionDto;
import com.ruanzh.pm.entity.vo.PmInviteCandidateVO;
import com.ruanzh.pm.entity.vo.PmProjectMemberManageVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectMemberManageService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysAccount;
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

import static com.ruanzh.pm.entity.table.PmProjectMemberManageTableDef.PM_PROJECT_MEMBER_MANAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmProjectMemberManageBizService} 单测（Mockito，不连 DB）：§6.3 申请/邀请 4 个端点：
 * 申请加入（固定 type=apply、account=当前账户；非成员可调用；已是成员 409；pending 唯一 409；项目不存在 404）、
 * 邀请加入（pm:member:invite；targetRole 不可 owner；expires_at 必填且晚于当前；不能邀请自己；已是成员/pending 409）、
 * 列表（项目存在性；非成员仅见自己——provider 过滤）、
 * 审批/同意（按 type 判权：apply 需 pm:member:approve 且不能自审；invite 仅被邀请人可同意、不可改 targetRoleId；
 * 通过写成员 + 记录终态；到期懒判定置 expired 并 400；已是终态 409；条件更新 0 行 409；afterCommit evict）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmProjectMemberManageBizServiceTest {

    @Mock
    private PmProjectMemberManageService pmProjectMemberManageService;
    @Mock
    private PmProjectMemberManageMapper pmProjectMemberManageMapper;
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
    @Mock
    private PmProjectMemberBizService pmProjectMemberBizService;
    @Mock
    private com.ruanzh.sys.dao.SysAccountMapper sysAccountMapper;

    private PmProjectMemberManageBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID currentAccountId = UUID.randomUUID();
    private final UUID otherAccountId = UUID.randomUUID();
    private final UUID recordId = UUID.randomUUID();
    private final UUID memberRoleId = UUID.randomUUID();
    private final UUID adminRoleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmProjectMemberManageBizService(pmProjectMemberManageService, pmProjectMemberManageMapper,
                pmProjectMemberService, pmProjectMemberMapper, pmProjectMapper, sysRoleMapper,
                mock(PmAccountNameResolver.class), projectPermissionService, pmProjectMemberBizService, null,
                sysAccountMapper);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
    }

    private static SysRole role(UUID id, String code) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setRoleCode(code);
        role.setScope("project");
        role.setStatus(1);
        return role;
    }

    private PmProjectMemberManage record(String type, String status, UUID accountId) {
        PmProjectMemberManage r = new PmProjectMemberManage();
        r.setId(recordId);
        r.setProjectId(projectId);
        r.setAccountId(accountId);
        r.setType(type);
        r.setStatus(status);
        r.setRequestedBy(type.equals(PmStatus.JOIN_TYPE_APPLY) ? accountId : currentAccountId);
        r.setTargetRoleId(type.equals(PmStatus.JOIN_TYPE_INVITE) ? memberRoleId : null);
        r.setVersion(0L);
        return r;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmProjectMemberManage> chainMock(boolean updated) {
        UpdateChain<PmProjectMemberManage> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any(), any(Boolean.class))).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    // ==================== POST /api/pm/project/{projectId}/join-requests ====================

    @Test
    void apply_success_createsPendingApply_selfAccount() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(null) // pending 查询
                .thenReturn(record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, currentAccountId)); // 回读
        doAnswer(inv -> {
            ((PmProjectMemberManage) inv.getArgument(0)).setId(recordId);
            return true;
        }).when(pmProjectMemberManageService).save(any(PmProjectMemberManage.class));

        PmProjectMemberManageVO vo = service.apply(projectId, new PmJoinRequestCreateDto("想加入"));

        assertEquals(recordId, vo.id());
        assertEquals(PmStatus.JOIN_TYPE_APPLY, vo.type());
        assertEquals(PmStatus.JOIN_STATUS_PENDING, vo.status());
        assertEquals(currentAccountId, vo.accountId(), "account_id=当前账户（不接受入参）");
        assertEquals(currentAccountId, vo.requestedBy(), "requested_by=申请人自己");
        ArgumentCaptor<PmProjectMemberManage> captor = ArgumentCaptor.forClass(PmProjectMemberManage.class);
        verify(pmProjectMemberManageService).save(captor.capture());
        PmProjectMemberManage saved = captor.getValue();
        assertEquals(PmStatus.JOIN_TYPE_APPLY, saved.getType(), "固定 type=apply");
        assertEquals(PmStatus.JOIN_STATUS_PENDING, saved.getStatus());
        assertEquals(currentAccountId, saved.getAccountId());
        assertEquals(currentAccountId, saved.getRequestedBy());
        assertEquals("想加入", saved.getMessage());
        assertNull(saved.getTargetRoleId(), "apply 不指定目标角色");
    }

    @Test
    void apply_alreadyMember409_duplicatePending409_projectNotFound404() {
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(new PmProjectMember());
        BusinessException exMember = assertThrows(BusinessException.class,
                () -> service.apply(projectId, new PmJoinRequestCreateDto(null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), exMember.getCode());
        assertTrue(exMember.getMessage().contains("已是项目成员"), exMember.getMessage());

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, currentAccountId));
        BusinessException exPending = assertThrows(BusinessException.class,
                () -> service.apply(projectId, new PmJoinRequestCreateDto(null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), exPending.getCode());
        assertTrue(exPending.getMessage().contains("已有待处理的申请或邀请"), exPending.getMessage());

        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException exMissing = assertThrows(BusinessException.class,
                () -> service.apply(projectId, new PmJoinRequestCreateDto(null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exMissing.getCode(), "项目不存在/已删 → 404");
        verify(pmProjectMemberManageService, never()).save(any(PmProjectMemberManage.class));
    }

    // ==================== POST /api/pm/project/{projectId}/invites ====================

    @Test
    void invite_success_createsPendingInvite_withTargetRoleAndExpiresAt() {
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(3);
        when(pmProjectMemberBizService.requireAssignableProjectRole(memberRoleId))
                .thenReturn(role(memberRoleId, PmPermissionCodes.ROLE_PROJECT_MEMBER));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(null)
                .thenReturn(record(PmStatus.JOIN_TYPE_INVITE, PmStatus.JOIN_STATUS_PENDING, otherAccountId));
        doAnswer(inv -> {
            ((PmProjectMemberManage) inv.getArgument(0)).setId(recordId);
            return true;
        }).when(pmProjectMemberManageService).save(any(PmProjectMemberManage.class));

        PmProjectMemberManageVO vo = service.invite(projectId,
                new PmInviteCreateDto(otherAccountId, memberRoleId, expiresAt, "来帮忙"));

        assertEquals(recordId, vo.id());
        assertEquals(PmStatus.JOIN_TYPE_INVITE, vo.type());
        assertEquals(PmStatus.JOIN_STATUS_PENDING, vo.status());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_INVITE);
        ArgumentCaptor<PmProjectMemberManage> captor = ArgumentCaptor.forClass(PmProjectMemberManage.class);
        verify(pmProjectMemberManageService).save(captor.capture());
        PmProjectMemberManage saved = captor.getValue();
        assertEquals(PmStatus.JOIN_TYPE_INVITE, saved.getType(), "固定 type=invite");
        assertEquals(otherAccountId, saved.getAccountId(), "account_id=被邀请人");
        assertEquals(currentAccountId, saved.getRequestedBy(), "requested_by=邀请人");
        assertEquals(memberRoleId, saved.getTargetRoleId());
        assertEquals(expiresAt, saved.getExpiresAt());
        assertEquals("来帮忙", saved.getMessage());
    }

    @Test
    void invite_cannotInviteSelf400_andExpiredExpiresAt400() {
        BusinessException exSelf = assertThrows(BusinessException.class,
                () -> service.invite(projectId, new PmInviteCreateDto(currentAccountId, memberRoleId,
                        LocalDateTime.now().plusDays(1), null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exSelf.getCode());
        assertTrue(exSelf.getMessage().contains("不能邀请自己"), exSelf.getMessage());

        when(pmProjectMemberBizService.requireAssignableProjectRole(memberRoleId))
                .thenReturn(role(memberRoleId, PmPermissionCodes.ROLE_PROJECT_MEMBER));
        BusinessException exExpired = assertThrows(BusinessException.class,
                () -> service.invite(projectId, new PmInviteCreateDto(otherAccountId, memberRoleId,
                        LocalDateTime.now().minusMinutes(1), null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exExpired.getCode());
        assertTrue(exExpired.getMessage().contains("过期时间"), exExpired.getMessage());
    }

    @Test
    void invite_ownerRoleRejectedByAssignableCheck_alreadyMember409_pending409_permission403() {
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(1);
        when(pmProjectMemberBizService.requireAssignableProjectRole(memberRoleId))
                .thenThrow(new BusinessException(ErrorCode.BAD_REQUEST, "不可直接授予 owner 角色，请使用转让 owner"));
        BusinessException exOwner = assertThrows(BusinessException.class,
                () -> service.invite(projectId, new PmInviteCreateDto(otherAccountId, memberRoleId, expiresAt, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exOwner.getCode());

        org.mockito.Mockito.reset(pmProjectMemberBizService);
        when(pmProjectMemberBizService.requireAssignableProjectRole(memberRoleId))
                .thenReturn(role(memberRoleId, PmPermissionCodes.ROLE_PROJECT_MEMBER));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProjectMember());
        BusinessException exMember = assertThrows(BusinessException.class,
                () -> service.invite(projectId, new PmInviteCreateDto(otherAccountId, memberRoleId, expiresAt, null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), exMember.getCode());

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(record(PmStatus.JOIN_TYPE_INVITE, PmStatus.JOIN_STATUS_PENDING, otherAccountId));
        BusinessException exPending = assertThrows(BusinessException.class,
                () -> service.invite(projectId, new PmInviteCreateDto(otherAccountId, memberRoleId, expiresAt, null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), exPending.getCode());

        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:member:invite"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_INVITE);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.invite(projectId, new PmInviteCreateDto(otherAccountId, memberRoleId, expiresAt, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
    }

    // ==================== GET /api/pm/project/{projectId}/join-requests ====================

    @Test
    void list_returnsProjectRows_filteredByProviderForNonMember() {
        when(pmProjectMemberManageMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(
                List.of(record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, currentAccountId)));
        List<PmProjectMemberManageVO> list = service.list(projectId);
        assertEquals(1, list.size());
        assertEquals(recordId, list.get(0).id());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmProjectMemberManageMapper).selectListByQuery(captor.capture());
        assertTrue(captor.getValue().toSQL().contains("`project_id` ="),
                "按项目查询；非成员仅见自己的记录由 provider（成员表特例）保证: " + captor.getValue().toSQL());
    }

    @Test
    void list_projectNotFound404() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.list(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(pmProjectMemberManageMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    // ==================== PUT /api/pm/join-request/{id}/decision ====================

    @Test
    void decide_applyApproved_defaultMemberRole_addsMember_updatesRecord_andEvictsCache() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId);
        PmProjectMemberManage after = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_APPROVED, otherAccountId);
        after.setTargetRoleId(memberRoleId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending, after);
        when(pmProjectMemberBizService.requireProjectRoleByCode(PmPermissionCodes.ROLE_PROJECT_MEMBER))
                .thenReturn(role(memberRoleId, PmPermissionCodes.ROLE_PROJECT_MEMBER));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        UpdateChain<PmProjectMemberManage> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            PmProjectMemberManageVO vo = service.decide(recordId,
                    new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null));
            assertEquals(PmStatus.JOIN_STATUS_APPROVED, vo.status());
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_APPROVE);
        // 写成员：projectId + accountId(申请人) + roleId(默认 project_member) + joinedAt
        ArgumentCaptor<PmProjectMember> memberCaptor = ArgumentCaptor.forClass(PmProjectMember.class);
        verify(pmProjectMemberService).save(memberCaptor.capture());
        PmProjectMember member = memberCaptor.getValue();
        assertEquals(projectId, member.getProjectId());
        assertEquals(otherAccountId, member.getAccountId());
        assertEquals(memberRoleId, member.getRoleId());
        assertNotNull(member.getJoinedAt());
        // 记录更新：status/handled_by/handled_at/target_role_id + 条件 version + status=pending + deleted=0
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.STATUS, PmStatus.JOIN_STATUS_APPROVED);
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.HANDLED_BY, currentAccountId);
        verify(chain).set(eq(PM_PROJECT_MEMBER_MANAGE.HANDLED_AT), any());
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.TARGET_ROLE_ID, memberRoleId);
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        assertEquals(recordId, whereCaptor.getValue().getValue(), "where 条件按记录 id");
        assertEquals("id", whereCaptor.getValue().getColumn().getName());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(3)).and(andCaptor.capture());
        java.util.List<Object> andValues = andCaptor.getAllValues().stream().map(QueryCondition::getValue).toList();
        assertTrue(andValues.contains(0L), "条件含 version=0: " + andValues);
        assertTrue(andValues.contains(PmStatus.JOIN_STATUS_PENDING), "条件含 status=pending: " + andValues);
        assertTrue(andValues.contains(0), "条件含 deleted=0: " + andValues);
        verify(chain).update();
        verify(projectPermissionService).evict(otherAccountId, projectId);
    }

    @Test
    void decide_applyApproved_withTargetRoleId_admin() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        when(pmProjectMemberBizService.requireAssignableProjectRole(adminRoleId))
                .thenReturn(role(adminRoleId, PmPermissionCodes.ROLE_PROJECT_ADMIN));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        UpdateChain<PmProjectMemberManage> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            service.decide(recordId, new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, adminRoleId));
        }
        ArgumentCaptor<PmProjectMember> captor = ArgumentCaptor.forClass(PmProjectMember.class);
        verify(pmProjectMemberService).save(captor.capture());
        assertEquals(adminRoleId, captor.getValue().getRoleId(), "apply 审批可改授 admin");
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.TARGET_ROLE_ID, adminRoleId);
    }

    @Test
    void decide_applyRejected_noMemberCreated_noTargetRole_set() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        UpdateChain<PmProjectMemberManage> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            service.decide(recordId, new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_REJECTED, null));
        }
        verify(pmProjectMemberService, never()).save(any(PmProjectMember.class));
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.STATUS, PmStatus.JOIN_STATUS_REJECTED);
        verify(chain, never()).set(eq(PM_PROJECT_MEMBER_MANAGE.TARGET_ROLE_ID), any());
        verify(projectPermissionService, never()).evict(any(), any());
    }

    @Test
    void decide_applyApproved_alreadyMember409_updateZeroRows409() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        when(pmProjectMemberBizService.requireProjectRoleByCode(PmPermissionCodes.ROLE_PROJECT_MEMBER))
                .thenReturn(role(memberRoleId, PmPermissionCodes.ROLE_PROJECT_MEMBER));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProjectMember());
        BusinessException ex409 = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode(), "该账户已是项目成员 → 409");
        verify(pmProjectMemberService, never()).save(any(PmProjectMember.class));

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        UpdateChain<PmProjectMemberManage> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.decide(recordId,
                    new PmJoinRequestDecisionDto(9L, PmStatus.JOIN_STATUS_APPROVED, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
        verify(projectPermissionService, never()).evict(any(), any());
    }

    @Test
    void decide_apply_selfApproval403_permission403_recordNotFound404() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, currentAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        BusinessException exSelf = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exSelf.getCode(), "不能审批自己的申请");
        assertTrue(exSelf.getMessage().contains("不能审批自己"), exSelf.getMessage());

        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:member:approve"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_APPROVE);
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode(), "成员无 pm:member:approve → 403");

        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode(), "记录不可见/不存在 → 404");
    }

    @Test
    void decide_apply_nonPendingRecord409() {
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_APPROVED, otherAccountId));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("已处理"), ex.getMessage());
    }

    @Test
    void decide_expiredRecord_lazySetsExpired_andRejects400() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId);
        pending.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        UpdateChain<PmProjectMemberManage> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.decide(recordId,
                    new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
            assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
            assertTrue(ex.getMessage().contains("已过期"), ex.getMessage());
            verify(chain).set(PM_PROJECT_MEMBER_MANAGE.STATUS, PmStatus.JOIN_STATUS_EXPIRED);
            verify(chain).update();
        }
        verify(pmProjectMemberService, never()).save(any(PmProjectMember.class));
    }

    @Test
    void decide_inviteApproved_onlyInvitee_targetRoleFromRecord_noTargetRoleChange() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_INVITE, PmStatus.JOIN_STATUS_PENDING,
                otherAccountId);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(otherAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        when(pmProjectMemberBizService.requireAssignableProjectRole(memberRoleId))
                .thenReturn(role(memberRoleId, PmPermissionCodes.ROLE_PROJECT_MEMBER));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        UpdateChain<PmProjectMemberManage> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            service.decide(recordId, new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null));
        }
        // 不要求 pm:member:approve（被邀请人本身可能是非成员）
        verify(projectPermissionService, never()).require(any(), anyString());
        ArgumentCaptor<PmProjectMember> captor = ArgumentCaptor.forClass(PmProjectMember.class);
        verify(pmProjectMemberService).save(captor.capture());
        assertEquals(memberRoleId, captor.getValue().getRoleId(), "邀请按记录的 target_role_id 授予");
        assertEquals(otherAccountId, captor.getValue().getAccountId());
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.STATUS, PmStatus.JOIN_STATUS_APPROVED);
        verify(chain).set(PM_PROJECT_MEMBER_MANAGE.HANDLED_BY, otherAccountId);
        verify(chain, never()).set(eq(PM_PROJECT_MEMBER_MANAGE.TARGET_ROLE_ID), any());
        verify(projectPermissionService).evict(otherAccountId, projectId);
    }

    @Test
    void decide_invite_nonInvitee403_targetRoleIdProvided400() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_INVITE, PmStatus.JOIN_STATUS_PENDING,
                otherAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        // 当前账户（另有其人的项目成员）不是被邀请人 → 403
        BusinessException exOther = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exOther.getCode());
        assertTrue(exOther.getMessage().contains("仅被邀请人"), exOther.getMessage());

        // 被邀请人传 targetRoleId → 400（invite 仅改 status/handled_by/handled_at）
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(otherAccountId);
        BusinessException exRole = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, adminRoleId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exRole.getCode());
        assertTrue(exRole.getMessage().contains("邀请不可修改目标角色"), exRole.getMessage());
    }

    @Test
    void decide_invite_targetRoleNoLongerAssignable_rejected() {
        PmProjectMemberManage pending = record(PmStatus.JOIN_TYPE_INVITE, PmStatus.JOIN_STATUS_PENDING,
                otherAccountId);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(otherAccountId);
        when(pmProjectMemberManageMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(pending);
        when(pmProjectMemberBizService.requireAssignableProjectRole(memberRoleId))
                .thenThrow(new BusinessException(ErrorCode.BAD_REQUEST, "项目角色已停用，不可授予"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.decide(recordId,
                new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        verify(pmProjectMemberService, never()).save(any(PmProjectMember.class));
    }

    @Test
    void searchInviteCandidates_requiresInvitePermission_blankKeywordSkipsQuery() {
        assertTrue(service.searchInviteCandidates(projectId, "   ").isEmpty());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.MEMBER_INVITE);
        verify(sysAccountMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void searchInviteCandidates_excludesSelfMembersPending_andEscapesLikeKeyword() {
        UUID pendingId = UUID.randomUUID();
        UUID candidateId = UUID.randomUUID();
        PmProjectMember existing = new PmProjectMember();
        existing.setAccountId(otherAccountId);
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(existing));
        PmProjectMemberManage pending = new PmProjectMemberManage();
        pending.setAccountId(pendingId);
        when(pmProjectMemberManageMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(pending));
        when(sysAccountMapper.selectListByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            assertTrue(SystemContext.isInternalQuery(), "账户搜索必须在内部查询上下文执行");
            return List.of(
                    account(currentAccountId, "我", "me"),
                    account(otherAccountId, "老八", "bot_laoba"),
                    account(pendingId, "待处理", "pending"),
                    account(candidateId, "  张三 ", "zhangsan"));
        });

        List<PmInviteCandidateVO> result = service.searchInviteCandidates(projectId, "a' OR '1'='1");

        assertEquals(1, result.size());
        assertEquals(candidateId, result.get(0).accountId());
        assertEquals("张三", result.get(0).accountName(), "昵称去空白后优先展示");
        assertEquals("zhangsan", result.get(0).loginName());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysAccountMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("a'' OR ''1''=''1"), "单引号必须转义后再拼入 LIKE: " + sql);
        assertFalse(sql.contains("LIKE '%a' OR"), "不得保留未转义的注入片段: " + sql);
    }

    @Test
    void searchInviteCandidates_fallsBackToLoginName_whenNicknameAndRealNameBlank() {
        UUID candidateId = UUID.randomUUID();
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        when(pmProjectMemberManageMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        when(sysAccountMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(account(candidateId, "  ", "bot_laoba")));

        List<PmInviteCandidateVO> result = service.searchInviteCandidates(projectId, "laoba");

        assertEquals(1, result.size());
        assertEquals("bot_laoba", result.get(0).accountName());
    }

    private static SysAccount account(UUID id, String nickname, String loginName) {
        SysAccount account = new SysAccount();
        account.setId(id);
        account.setNickname(nickname);
        account.setLoginName(loginName);
        return account;
    }

    @Test
    void toVo_nullSafe() {
        assertNull(PmProjectMemberManageBizService.toVo(null, java.util.Map.of()));
        var vo = PmProjectMemberManageBizService.toVo(
                record(PmStatus.JOIN_TYPE_APPLY, PmStatus.JOIN_STATUS_PENDING, otherAccountId),
                java.util.Map.of(otherAccountId, "老八"));
        assertNotNull(vo);
        assertEquals("老八", vo.accountName());
    }
}
