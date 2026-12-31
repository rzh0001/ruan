package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.context.SystemContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberManageMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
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
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectMemberManageTableDef.PM_PROJECT_MEMBER_MANAGE;
import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

/**
 * 项目加入申请/邀请业务服务（{@code pm_project_member_manage}，PM 技术设计 §6.3 / §6.6）。
 *
 * <p><b>不提供直接加成员接口</b>：成员进入统一走「申请 → 审批」或「邀请 → 被邀请人同意」流程；通过后按
 * target_role_id 写 {@code pm_project_member}。同一 account+project 只允许一条 {@code pending}
 * （业务层控制：申请/邀请前先查 pending，已有则 409「已有待处理的申请或邀请」）。</p>
 *
 * <ul>
 *     <li>{@code POST /api/pm/project/{projectId}/join-requests}：申请加入（固定 {@code type=apply}、
 *         {@code account_id=当前账户}；web 非成员可调用，需项目存在未删且当前账户非成员；
 *         API Key 须 {@code key.allowedPermissionCodes} 含 {@code pm:member:invite} 或 {@code pm:member:update}
 *         任一成员写码，只读 key 一律 403 且不写申请记录）；</li>
 *     <li>{@code POST /api/pm/project/{projectId}/invites}：邀请加入（{@code pm:member:invite}；固定
 *         {@code type=invite}；{@code targetRoleId} 须为有效项目角色且不可为 {@code project_owner}；
 *         {@code expiresAt} 必填且须晚于当前时间；不能邀请自己 / 已是成员 / 已有 pending）；</li>
 *     <li>{@code GET /api/pm/project/{projectId}/invite-candidates}：邀请候选人搜索（{@code pm:member:invite}；
 *         按昵称/真实姓名/登录名模糊匹配启用账户，排除当前账户、现有成员与待处理记录）；</li>
     *     <li>{@code GET /api/pm/project/{projectId}/join-requests}：申请/邀请列表（项目成员看全部；
     *         非成员仅可见自己的记录——由 {@code PmProjectScopeProvider} 的成员表特例
     *         {@code account_id=当前用户 OR 项目成员} 自动过滤；API Key 请求另须 {@code pm:member:read}）；</li>
 *     <li>{@code PUT /api/pm/join-request/{id}/decision}：审批/同意（按 {@code type} 判权）：
 *         <ul>
 *             <li>{@code apply}：项目域 {@code pm:member:approve}（admin/owner 审批）；可选 {@code targetRoleId}
 *                 改授（有效项目角色、不可 owner；不传默认 project_member）；通过后写成员；</li>
 *             <li>{@code invite}：仅被邀请人（record.accountId=当前账户）可同意；仅允许改
 *                 {@code status/handled_by/handled_at}（传 targetRoleId → 400）；通过后按邀请的
 *                 {@code target_role_id} 写成员；</li>
 *         </ul>
 *         到期（{@code expires_at} 已过）懒判定：在<b>独立 REQUIRES_NEW 事务</b>中置 {@code status=expired}
 *         并提交后，再在外层抛 400（否则外层事务回滚会把 expired 一起撤销）；已是终态（含 expired）→ 409。</li>
 * </ul>
 *
 * <p>写操作后（审批/同意通过写成员）经 {@link ProjectPermissionService#evict(UUID, UUID)} 事务提交后失效
 * 新成员的项目权限缓存。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmProjectMemberManageBizService {

    private final PmProjectMemberManageService pmProjectMemberManageService;
    private final PmProjectMemberManageMapper pmProjectMemberManageMapper;
    private final PmProjectMemberService pmProjectMemberService;
    private final PmProjectMemberMapper pmProjectMemberMapper;
    private final PmProjectMapper pmProjectMapper;
    private final SysRoleMapper sysRoleMapper;
    private final PmAccountNameResolver accountNameResolver;
    private final ProjectPermissionService projectPermissionService;
    private final PmProjectMemberBizService pmProjectMemberBizService;
    /**
     * 事务管理器提供者（Spring 容器注入 {@code ObjectProvider}；纯单测未提供时为 null → 退化为无独立事务
     * 直接执行）。仅用于到期懒判定置 expired 的 REQUIRES_NEW 独立事务（见 {@link #markExpiredInNewTx}）。
     */
    private final ObjectProvider<PlatformTransactionManager> transactionManagerProvider;
    private final SysAccountMapper sysAccountMapper;

    /**
     * 申请加入项目（固定 {@code type=apply}、{@code account_id=当前登录账户}；web 非成员可调用；
     * API Key 另须 {@code key.allowedPermissionCodes} 含 {@code pm:member:invite} 或 {@code pm:member:update}）。
     *
     * @param projectId 项目 ID
     * @param dto       申请参数（可空，仅 message）
     * @return 新建的申请记录 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectMemberManageVO apply(UUID projectId, PmJoinRequestCreateDto dto) {
        UUID accountId = projectPermissionService.requireCurrentAccountId();
        // API Key 申请加入写约束：申请人尚非目标项目成员（无该项目角色），判 key 侧成员写码上限；web 原行为不变
        projectPermissionService.requireAnyApiKeyPermission(
                PmPermissionCodes.MEMBER_INVITE, PmPermissionCodes.MEMBER_UPDATE);
        requireProjectExists(projectId);
        if (findMember(projectId, accountId) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "已是项目成员，无需申请");
        }
        assertNoPending(projectId, accountId);
        PmProjectMemberManage record = new PmProjectMemberManage();
        record.setProjectId(projectId);
        record.setAccountId(accountId);
        record.setType(PmStatus.JOIN_TYPE_APPLY);
        record.setStatus(PmStatus.JOIN_STATUS_PENDING);
        record.setRequestedBy(accountId);
        record.setMessage(dto == null ? null : dto.message());
        pmProjectMemberManageService.save(record);
        PmProjectMemberManage fresh = reload(record.getId());
        return toVo(fresh != null ? fresh : record, namesOf(record));
    }

    /**
     * 邀请加入项目（{@code pm:member:invite}；固定 {@code type=invite}；{@code targetRoleId} 不可为
     * project_owner；{@code expiresAt} 必填且晚于当前时间）。
     *
     * @param projectId 项目 ID
     * @param dto       邀请参数
     * @return 新建的邀请记录 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectMemberManageVO invite(UUID projectId, PmInviteCreateDto dto) {
        projectPermissionService.require(projectId, PmPermissionCodes.MEMBER_INVITE);
        UUID inviterAccountId = projectPermissionService.requireCurrentAccountId();
        UUID invitee = dto.accountId();
        if (inviterAccountId.equals(invitee)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不能邀请自己加入项目");
        }
        SysRole targetRole = pmProjectMemberBizService.requireAssignableProjectRole(dto.targetRoleId());
        if (!dto.expiresAt().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邀请过期时间必须晚于当前时间");
        }
        if (findMember(projectId, invitee) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "该账户已是项目成员");
        }
        assertNoPending(projectId, invitee);
        PmProjectMemberManage record = new PmProjectMemberManage();
        record.setProjectId(projectId);
        record.setAccountId(invitee);
        record.setType(PmStatus.JOIN_TYPE_INVITE);
        record.setStatus(PmStatus.JOIN_STATUS_PENDING);
        record.setRequestedBy(inviterAccountId);
        record.setTargetRoleId(targetRole.getId());
        record.setExpiresAt(dto.expiresAt());
        record.setMessage(dto.message());
        pmProjectMemberManageService.save(record);
        PmProjectMemberManage fresh = reload(record.getId());
        return toVo(fresh != null ? fresh : record, namesOf(record));
    }

    /**
     * 申请/邀请列表：项目成员看全部；非成员仅可见自己的记录（数据权限方言的成员表特例自动过滤）。
     * 项目不存在/已逻辑删 → 404。
     *
     * @param projectId 项目 ID
     * @return 申请/邀请列表（按 created 倒序）
     */
    public List<PmProjectMemberManageVO> list(UUID projectId) {
        projectPermissionService.requireCurrentAccountId();
        projectPermissionService.requireApiKeyProjectRead(projectId, PmPermissionCodes.MEMBER_READ);
        requireProjectExists(projectId);
        List<PmProjectMemberManage> rows = pmProjectMemberManageMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER_MANAGE.PROJECT_ID.eq(projectId))
                .orderBy(PM_PROJECT_MEMBER_MANAGE.CREATED.desc(), PM_PROJECT_MEMBER_MANAGE.ID.desc()));
        Set<UUID> accountIds = new LinkedHashSet<>();
        if (rows != null) {
            for (PmProjectMemberManage row : rows) {
                if (row != null) {
                    accountIds.add(row.getAccountId());
                    accountIds.add(row.getRequestedBy());
                }
            }
        }
        Map<UUID, String> names = accountNameResolver.namesOf(accountIds);
        List<PmProjectMemberManageVO> result = new ArrayList<>();
        if (rows != null) {
            for (PmProjectMemberManage row : rows) {
                if (row != null) {
                    result.add(toVo(row, names));
                }
            }
        }
        return result;
    }

    /**
     * 审批/同意加入申请或邀请（按 {@code type} 判权；带 {@code version}）。
     *
     * @param id  申请/邀请记录 ID
     * @param dto 决定参数（version、status 必填；targetRoleId 仅 apply 可传）
     * @return 更新后的记录 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectMemberManageVO decide(UUID id, PmJoinRequestDecisionDto dto) {
        PmProjectMemberManage record = requireRecord(id);
        UUID accountId = projectPermissionService.requireCurrentAccountId();
        requireProjectExists(record.getProjectId());
        String type = record.getType();
        if (PmStatus.JOIN_TYPE_APPLY.equals(type)) {
            projectPermissionService.require(record.getProjectId(), PmPermissionCodes.MEMBER_APPROVE);
            if (accountId.equals(record.getAccountId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "不能审批自己的申请");
            }
        } else if (PmStatus.JOIN_TYPE_INVITE.equals(type)) {
            // 仅被邀请人（record.accountId）可同意邀请；非邀请人（含同项目成员）→ 403
            if (!accountId.equals(record.getAccountId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "仅被邀请人可同意邀请");
            }
            if (dto.targetRoleId() != null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "邀请不可修改目标角色");
            }
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未知的申请类型: " + type);
        }
        if (!PmStatus.JOIN_STATUS_PENDING.equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "该申请已处理，不可重复审批");
        }
        LocalDateTime now = LocalDateTime.now();
        // 到期懒判定：置 expired 必须在独立事务（REQUIRES_NEW）提交，再抛 400 让外层回滚（详见 markExpiredInNewTx）
        if (record.getExpiresAt() != null && !record.getExpiresAt().isAfter(now)) {
            markExpiredInNewTx(record);
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该申请已过期");
        }
        boolean approved = PmStatus.JOIN_STATUS_APPROVED.equals(dto.status());
        UUID grantedRoleId = null;
        if (approved) {
            if (PmStatus.JOIN_TYPE_APPLY.equals(type)) {
                grantedRoleId = dto.targetRoleId() != null
                        ? pmProjectMemberBizService.requireAssignableProjectRole(dto.targetRoleId()).getId()
                        : pmProjectMemberBizService.requireProjectRoleByCode(
                                PmPermissionCodes.ROLE_PROJECT_MEMBER).getId();
            } else {
                // invite：按邀请记录上的 target_role_id 授予（再次校验其仍为有效项目角色且非 owner）
                grantedRoleId = pmProjectMemberBizService.requireAssignableProjectRole(
                        record.getTargetRoleId()).getId();
            }
            addMember(record, grantedRoleId, now);
        }
        UpdateChain<PmProjectMemberManage> chain = UpdateChain.of(PmProjectMemberManage.class)
                .set(PM_PROJECT_MEMBER_MANAGE.STATUS, dto.status())
                .set(PM_PROJECT_MEMBER_MANAGE.HANDLED_BY, accountId)
                .set(PM_PROJECT_MEMBER_MANAGE.HANDLED_AT, now);
        if (PmStatus.JOIN_TYPE_APPLY.equals(type) && approved) {
            // apply 通过：记录最终授予的角色（apply 可改授，可选 targetRoleId/默认 member）
            chain.set(PM_PROJECT_MEMBER_MANAGE.TARGET_ROLE_ID, grantedRoleId);
        }
        boolean updated = chain
                .where(PM_PROJECT_MEMBER_MANAGE.ID.eq(id))
                .and(PM_PROJECT_MEMBER_MANAGE.VERSION.eq(dto.version()))
                .and(PM_PROJECT_MEMBER_MANAGE.STATUS.eq(PmStatus.JOIN_STATUS_PENDING))
                .and(PM_PROJECT_MEMBER_MANAGE.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        if (approved) {
            projectPermissionService.evict(record.getAccountId(), record.getProjectId());
        }
        PmProjectMemberManage fresh = reload(id);
        return toVo(fresh != null ? fresh : record, namesOf(record));
    }

    // ======================= 内部辅助 =======================

    /** 按 id 加载申请/邀请记录（受数据权限过滤：非成员看不到他人记录、被邀请人可见自己的记录）→ 404。 */
    private PmProjectMemberManage requireRecord(UUID id) {
        PmProjectMemberManage record = id == null ? null
                : pmProjectMemberManageMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER_MANAGE.ID.eq(id)));
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "申请记录不存在或不可见");
        }
        return record;
    }

    /**
     * 项目存在且未逻辑删（仅返回存在性，不返回项目数据）：非成员看不到 {@code pm_project}（数据权限过滤），
     * 申请加入等「非成员可调用」的场景需用内部身份做存在性探测（沿用创建项目 KEY 唯一性探测的做法）。
     */
    private void requireProjectExists(UUID projectId) {
        Boolean exists = SystemContext.callAsInternal(() -> pmProjectMapper.selectOneByQuery(
                QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId))) != null);
        if (!Boolean.TRUE.equals(exists)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在");
        }
    }

    private PmProjectMember findMember(UUID projectId, UUID accountId) {
        return pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(accountId)));
    }

    /** 同一 account+project 只允许一条 pending（业务层控制）。 */
    private void assertNoPending(UUID projectId, UUID accountId) {
        PmProjectMemberManage pending = pmProjectMemberManageMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER_MANAGE.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER_MANAGE.ACCOUNT_ID.eq(accountId))
                .and(PM_PROJECT_MEMBER_MANAGE.STATUS.eq(PmStatus.JOIN_STATUS_PENDING)));
        if (pending != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "已有待处理的申请或邀请");
        }
    }

    /**
     * 到期懒判定：在<b>独立事务（REQUIRES_NEW）</b>里把 pending 记录置为 {@code expired} 并提交。
     *
     * <p><b>为什么必须 REQUIRES_NEW</b>：{@link #decide} 是 {@code @Transactional(rollbackFor = Exception.class)}，
     * 过期分支置 expired 之后立即抛 400，外层事务回滚；若 expired 的 UPDATE 与 decide 同事务，回滚会把刚写的
     * expired 一起撤销 → expired 永远落不了库，下次调用仍走过期分支永远 400，永远到不了「已处理」409。
     * 故用 {@link TransactionTemplate} + {@code PROPAGATION_REQUIRES_NEW}（编程式事务，不经代理，自调用也生效）
     * 先独立提交 expired，再让外层抛 400 回滚。外层对记录只是普通 SELECT（无行锁），不阻塞内层；内层提交后
     * 外层立即抛错回滚，不再读该行，不存在快照读旧值的问题。</p>
     *
     * <p>条件更新带 {@code version + status=pending + deleted=0}（并发只允许一个事务置成功）；
     * 命中 0 行（并发已被审批通过 / 已置 expired / 版本变化）→ 当前读（{@code FOR UPDATE}）最新记录：
     * 已是终态（approved/rejected/expired）→ 抛 409「该申请已处理，不可重复审批」（幂等，不重复置 expired）；
     * 仍 pending → 返回交由调用方按 400「该申请已过期」拒绝。</p>
     *
     * <p>并发语义：{@code executeRequiresNew} 会短时挂起外层事务、开新事务；数据库/事务异常直接向上抛
     * （不吞，避免「告知已过期但 expired 未落库」）。</p>
     */
    private void markExpiredInNewTx(PmProjectMemberManage record) {
        Boolean updated = executeRequiresNew(() -> UpdateChain.of(PmProjectMemberManage.class)
                .set(PM_PROJECT_MEMBER_MANAGE.STATUS, PmStatus.JOIN_STATUS_EXPIRED)
                .where(PM_PROJECT_MEMBER_MANAGE.ID.eq(record.getId()))
                .and(PM_PROJECT_MEMBER_MANAGE.VERSION.eq(record.getVersion()))
                .and(PM_PROJECT_MEMBER_MANAGE.STATUS.eq(PmStatus.JOIN_STATUS_PENDING))
                .and(PM_PROJECT_MEMBER_MANAGE.DELETED.eq(0))
                .update());
        if (Boolean.TRUE.equals(updated)) {
            return;
        }
        // 命中 0 行（并发）：当前读（FOR UPDATE）最新记录，已是终态 → 409 幂等回应
        PmProjectMemberManage latest = pmProjectMemberManageMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER_MANAGE.ID.eq(record.getId()))
                .forUpdate());
        if (latest != null && !PmStatus.JOIN_STATUS_PENDING.equals(latest.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "该申请已处理，不可重复审批");
        }
        // 仍 pending（版本变化等）：返回，由调用方抛 400「该申请已过期」
    }

    /**
     * 在独立 REQUIRES_NEW 事务内执行（编程式 {@link TransactionTemplate}，确保自调用也生效）。
     *
     * <p>Spring 容器中由注入的 {@code PlatformTransactionManager} 提供；纯单测未注入（provider 为 null
     * 或取不到 manager）时退化为直接执行（与 {@code BaseServiceImpl} 事务模板的缺省退化语义一致）。</p>
     */
    private Boolean executeRequiresNew(java.util.function.Supplier<Boolean> action) {
        ObjectProvider<PlatformTransactionManager> provider = transactionManagerProvider;
        PlatformTransactionManager manager = provider == null ? null : provider.getIfAvailable();
        if (manager == null) {
            return action.get();
        }
        TransactionTemplate template = new TransactionTemplate(manager);
        template.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
        return template.execute(status -> action.get());
    }

    /** 审批/同意通过 → 写 pm_project_member（加入时间 now，角色为授予角色）；已是成员 → 409。 */
    private void addMember(PmProjectMemberManage record, UUID grantedRoleId, LocalDateTime now) {
        if (grantedRoleId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少要授予的项目角色");
        }
        if (findMember(record.getProjectId(), record.getAccountId()) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "该账户已是项目成员");
        }
        PmProjectMember member = new PmProjectMember();
        member.setProjectId(record.getProjectId());
        member.setAccountId(record.getAccountId());
        member.setRoleId(grantedRoleId);
        member.setJoinedAt(now);
        pmProjectMemberService.save(member);
    }

    private PmProjectMemberManage reload(UUID id) {
        return pmProjectMemberManageMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER_MANAGE.ID.eq(id)));
    }

    /** 实体 → VO（响应不暴露 deleted/delete_time）。 */
    static PmProjectMemberManageVO toVo(PmProjectMemberManage entity, Map<UUID, String> names) {
        if (entity == null) {
            return null;
        }
        return new PmProjectMemberManageVO(entity.getId(), entity.getProjectId(), entity.getAccountId(),
                entity.getType(), entity.getStatus(), entity.getRequestedBy(), entity.getHandledBy(),
                entity.getHandledAt(), entity.getTargetRoleId(), entity.getExpiresAt(), entity.getMessage(),
                entity.getCreated(), entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(),
                entity.getVersion(), names.get(entity.getAccountId()), names.get(entity.getRequestedBy()));
    }

    /**
     * 邀请候选人搜索（{@code GET /api/pm/project/{projectId}/invite-candidates}）：需 {@code pm:member:invite}；
     * 按昵称/真实姓名/登录名模糊匹配启用状态账户，排除当前账户、项目现有成员与待处理申请/邀请，
     * 按登录名排序最多返回 20 条。
     *
     * <p>MyBatis-Flex 的 {@code like} 参数会内联进 SQL 文本且不转义引号，关键字按 MySQL 字符串规则转义
     * 单引号、反斜杠与 LIKE 通配符后再拼接；账户查询在内部上下文执行（仅取展示名相关字段，权限由
     * {@code pm:member:invite} 前置校验保证）。</p>
     *
     * @param projectId 项目 ID
     * @param keyword   搜索关键字（去首尾空白后为空返回空列表，超过 50 字符截断）
     * @return 候选人列表（账户 ID、展示名、登录名）
     */
    public List<PmInviteCandidateVO> searchInviteCandidates(UUID projectId, String keyword) {
        projectPermissionService.require(projectId, PmPermissionCodes.MEMBER_INVITE);
        UUID selfId = projectPermissionService.requireCurrentAccountId();
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.isEmpty()) {
            return List.of();
        }
        if (kw.length() > 50) {
            kw = kw.substring(0, 50);
        }
        Set<UUID> excluded = new LinkedHashSet<>();
        if (selfId != null) {
            excluded.add(selfId);
        }
        List<PmProjectMember> members = pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_PROJECT_MEMBER.ACCOUNT_ID)
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId)));
        if (members != null) {
            for (PmProjectMember member : members) {
                if (member != null && member.getAccountId() != null) {
                    excluded.add(member.getAccountId());
                }
            }
        }
        List<PmProjectMemberManage> pending = pmProjectMemberManageMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_PROJECT_MEMBER_MANAGE.ACCOUNT_ID)
                .where(PM_PROJECT_MEMBER_MANAGE.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER_MANAGE.STATUS.eq(PmStatus.JOIN_STATUS_PENDING)));
        if (pending != null) {
            for (PmProjectMemberManage row : pending) {
                if (row != null && row.getAccountId() != null) {
                    excluded.add(row.getAccountId());
                }
            }
        }
        String escaped = kw.replace("\\", "\\\\").replace("'", "''")
                .replace("%", "\\%").replace("_", "\\_");
        List<SysAccount> accounts = SystemContext.callAsInternal(() -> sysAccountMapper.selectListByQuery(
                QueryWrapper.create()
                        .select(SYS_ACCOUNT.ID, SYS_ACCOUNT.NICKNAME, SYS_ACCOUNT.REAL_NAME, SYS_ACCOUNT.LOGIN_NAME)
                        .where(SYS_ACCOUNT.STATUS.eq(SysAccountConstant.STATUS_ACTIVATE))
                        .and(SYS_ACCOUNT.NICKNAME.like(escaped)
                                .or(SYS_ACCOUNT.REAL_NAME.like(escaped))
                                .or(SYS_ACCOUNT.LOGIN_NAME.like(escaped)))
                        .orderBy(SYS_ACCOUNT.LOGIN_NAME.asc(), SYS_ACCOUNT.ID.asc())
                        .limit(50)));
        List<PmInviteCandidateVO> result = new ArrayList<>();
        if (accounts != null) {
            for (SysAccount account : accounts) {
                if (account == null || account.getId() == null || excluded.contains(account.getId())) {
                    continue;
                }
                result.add(new PmInviteCandidateVO(account.getId(),
                        PmAccountNameResolver.firstNonBlank(account.getNickname(), account.getRealName(),
                                account.getLoginName()),
                        account.getLoginName()));
                if (result.size() >= 20) {
                    break;
                }
            }
        }
        return result;
    }

    private Map<UUID, String> namesOf(PmProjectMemberManage record) {
        return accountNameResolver.namesOf(java.util.Arrays.asList(record.getAccountId(), record.getRequestedBy()));
    }
}
