package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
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
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.sys.entity.table.SysRoleTableDef.SYS_ROLE;

/**
 * 项目成员业务服务（{@code pm_project_member}，PM 技术设计 §6.3 / §6.6）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/project/{projectId}/members}：成员列表（项目成员 / superAdmin / {@code pm:project:manage}
 *         可见项目；API Key 请求另须 {@code pm:member:read}）；</li>
 *     <li>{@code PUT /api/pm/project/{projectId}/members/{memberId}}：改角色（{@code pm:member:update}；带 {@code version}；
 *         admin 不可动 owner、任何人都不能给自己改角色/升权；新角色须 {@code scope=project} 且 {@code status=1}
 *         且非 {@code project_owner}）；</li>
 *     <li>{@code DELETE /api/pm/project/{projectId}/members/{memberId}}：移出成员（{@code pm:member:remove}；带
 *         {@code version}；逻辑删 {@code deleted=1, delete_time=毫秒}；owner 不可移除）；</li>
 *     <li>{@code PUT /api/pm/project/{projectId}/owner}：转让 owner（<b>仅 owner</b>；带 {@code version}；事务内
 *         {@code SELECT ... FOR UPDATE} 锁 {@code pm_project} 行，旧 owner→admin、新 owner→owner 原子完成）。</li>
 * </ul>
 *
 * <p><b>判权顺序</b>（沿用 2a 约定）：先按 id 查实体（受 {@code PmProjectScopeProvider} 过滤，不可见 → 404）→
 * 再 {@code ProjectPermissionService.require(projectId, code)}（非成员/项目已删 404、成员无码 403）→
 * 再 {@code UpdateChain} 条件更新（WHERE id + version + deleted=0，命中 0 行 → 409
 * 「数据已被其他用户修改，请刷新后重试」）。</p>
 *
 * <p><b>角色写入校验</b>：写入成员/改角色/邀请目标/审批授予时，目标角色必须是 {@code sys_role}
 * {@code scope=project} 且 {@code status=1} 的「有效项目角色」，且不能是 {@code project_owner}
 * （owner 只能经「转让 owner」变更，保证 owner 唯一）；{@link PmPermissionCodes#ROLE_PROJECT_OWNER} 等语义常量。
 * 固定角色（project_owner 等）按 {@code role_code} 识别，不写死角色 id。</p>
 *
 * <p><b>缓存</b>：成员角色变更/移出/owner 转让后经 {@link ProjectPermissionService#evict(UUID, UUID)}
 * 事务提交后失效受影响账户的项目权限缓存（60s TTL 兜底）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmProjectMemberBizService {

    private final PmProjectMemberService pmProjectMemberService;
    private final PmProjectMemberMapper pmProjectMemberMapper;
    private final PmProjectMapper pmProjectMapper;
    private final SysRoleMapper sysRoleMapper;
    private final PmAccountNameResolver accountNameResolver;
    private final ProjectPermissionService projectPermissionService;

    /**
     * 项目成员列表（项目成员 / superAdmin / {@code pm:project:manage} 可见项目；不可见 → 404）。
     *
     * @param projectId 项目 ID
     * @return 成员列表（按 joinedAt 升序）
     */
    public List<PmProjectMemberVO> listMembers(UUID projectId) {
        projectPermissionService.requireApiKeyProjectRead(projectId, PmPermissionCodes.MEMBER_READ);
        projectPermissionService.requireVisibleProject(projectId);
        List<PmProjectMember> members = pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .orderBy(PM_PROJECT_MEMBER.JOINED_AT.asc(), PM_PROJECT_MEMBER.ID.asc()));
        Map<UUID, String> roleCodeById = roleCodes(members);
        Map<UUID, String> accountNames = accountNameResolver.namesOf(
                members == null ? List.of() : members.stream().map(PmProjectMember::getAccountId).toList());
        List<PmProjectMemberVO> result = new ArrayList<>();
        if (members != null) {
            for (PmProjectMember member : members) {
                if (member != null) {
                    result.add(toVo(member, roleCodeById.get(member.getRoleId()),
                            accountNames.get(member.getAccountId())));
                }
            }
        }
        return result;
    }

    /**
     * 修改项目成员角色（{@code pm:member:update}；带 {@code version}）。
     *
     * <p>规则：admin 不可动 owner（目标当前是 {@code project_owner} → 403）；任何人不能给自己改角色（403）；
     * 新角色必须为有效项目角色（{@code scope=project}、{@code status=1}）且不能是 {@code project_owner}（400）。</p>
     *
     * @param projectId 项目 ID
     * @param memberId  成员记录 ID
     * @param dto       更新参数（version、roleId 必填）
     * @return 更新后的成员 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectMemberVO updateRole(UUID projectId, UUID memberId, PmProjectMemberUpdateDto dto) {
        PmProjectMember member = requireMemberOfProject(projectId, memberId);
        projectPermissionService.require(projectId, PmPermissionCodes.MEMBER_UPDATE);
        UUID currentAccountId = projectPermissionService.requireCurrentAccountId();
        if (currentAccountId.equals(member.getAccountId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能修改自己的项目角色");
        }
        SysRole currentRole = findRoleById(member.getRoleId());
        if (currentRole != null && PmPermissionCodes.ROLE_PROJECT_OWNER.equals(currentRole.getRoleCode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能修改项目负责人角色，请使用转让 owner");
        }
        SysRole newRole = requireAssignableProjectRole(dto.roleId());
        boolean updated = UpdateChain.of(PmProjectMember.class)
                .set(PM_PROJECT_MEMBER.ROLE_ID, newRole.getId())
                .where(PM_PROJECT_MEMBER.ID.eq(memberId))
                .and(PM_PROJECT_MEMBER.VERSION.eq(dto.version()))
                .and(PM_PROJECT_MEMBER.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        projectPermissionService.evict(member.getAccountId(), projectId);
        PmProjectMember fresh = reloadMember(memberId);
        return toVo(fresh != null ? fresh : member, newRole.getRoleCode(),
                accountNameResolver.nameOf(member.getAccountId()));
    }

    /**
     * 移出项目成员（{@code pm:member:remove}；带 {@code version}；逻辑删）。
     *
     * <p>owner 不可移除（403「不能移除项目负责人」）。</p>
     *
     * @param projectId 项目 ID
     * @param memberId  成员记录 ID
     * @param req       删除参数（version 必填）
     * @return true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean removeMember(UUID projectId, UUID memberId, DeletePmProjectMemberReq req) {
        PmProjectMember member = requireMemberOfProject(projectId, memberId);
        projectPermissionService.require(projectId, PmPermissionCodes.MEMBER_REMOVE);
        SysRole currentRole = findRoleById(member.getRoleId());
        if (currentRole != null && PmPermissionCodes.ROLE_PROJECT_OWNER.equals(currentRole.getRoleCode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能移除项目负责人");
        }
        boolean updated = UpdateChain.of(PmProjectMember.class)
                .set(PM_PROJECT_MEMBER.DELETED, 1)
                .set(PM_PROJECT_MEMBER.DELETE_TIME, System.currentTimeMillis())
                .where(PM_PROJECT_MEMBER.ID.eq(memberId))
                .and(PM_PROJECT_MEMBER.VERSION.eq(req.version()))
                .and(PM_PROJECT_MEMBER.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        projectPermissionService.evict(member.getAccountId(), projectId);
        return true;
    }

    /**
     * 转让项目 owner（<b>仅 owner</b>；带 {@code version}；{@code SELECT ... FOR UPDATE} 锁 {@code pm_project} 行）。
     *
     * <p>事务内：锁 pm_project 行并校验 {@code version}（不符 → 409）→ 新 owner 必须是当前项目成员且不能是
     * 自己 → 旧 owner 成员角色改为 {@code project_admin}、新 owner 成员角色改为 {@code project_owner}
     * （各自带成员 version 条件更新）→ 递增 pm_project.version（条件更新，使并发转让的第二方 409）→
     * 提交后失效双方项目权限缓存。</p>
     *
     * @param projectId 项目 ID
     * @param dto       转让参数（version、newOwnerAccountId 必填）
     * @return 转让后的项目 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectVO transferOwner(UUID projectId, PmProjectOwnerTransferDto dto) {
        projectPermissionService.requireProjectOwner(projectId);
        UUID currentAccountId = projectPermissionService.requireCurrentAccountId();
        UUID newOwnerAccountId = dto.newOwnerAccountId();
        if (currentAccountId.equals(newOwnerAccountId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新负责人不能是当前负责人");
        }
        // 1) SELECT ... FOR UPDATE 锁 pm_project 行（受数据权限过滤：owner 可见）；校验 version
        PmProject project = pmProjectMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT.ID.eq(projectId))
                .forUpdate());
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见");
        }
        if (!Objects.equals(project.getVersion(), dto.version())) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        // 2) 新 owner 必须是当前项目成员
        PmProjectMember newOwnerMember = findMember(projectId, newOwnerAccountId);
        if (newOwnerMember == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新负责人必须是当前项目成员");
        }
        PmProjectMember oldOwnerMember = findMember(projectId, currentAccountId);
        if (oldOwnerMember == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "项目负责人成员记录不存在");
        }
        SysRole ownerRole = requireProjectRoleByCode(PmPermissionCodes.ROLE_PROJECT_OWNER);
        SysRole adminRole = requireProjectRoleByCode(PmPermissionCodes.ROLE_PROJECT_ADMIN);
        // 3) 旧 owner → admin（带成员 version 条件）
        boolean oldUpdated = UpdateChain.of(PmProjectMember.class)
                .set(PM_PROJECT_MEMBER.ROLE_ID, adminRole.getId())
                .where(PM_PROJECT_MEMBER.ID.eq(oldOwnerMember.getId()))
                .and(PM_PROJECT_MEMBER.VERSION.eq(oldOwnerMember.getVersion()))
                .and(PM_PROJECT_MEMBER.DELETED.eq(0))
                .update();
        if (!oldUpdated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        // 4) 新 owner → owner（带成员 version 条件）
        boolean newUpdated = UpdateChain.of(PmProjectMember.class)
                .set(PM_PROJECT_MEMBER.ROLE_ID, ownerRole.getId())
                .where(PM_PROJECT_MEMBER.ID.eq(newOwnerMember.getId()))
                .and(PM_PROJECT_MEMBER.VERSION.eq(newOwnerMember.getVersion()))
                .and(PM_PROJECT_MEMBER.DELETED.eq(0))
                .update();
        if (!newUpdated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        // 5) 递增 pm_project.version（条件更新）：并发转让/并发改项目设置的失败方 409
        boolean versionBumped = UpdateChain.of(PmProject.class)
                .where(PM_PROJECT.ID.eq(projectId))
                .and(PM_PROJECT.VERSION.eq(dto.version()))
                .and(PM_PROJECT.DELETED.eq(0))
                .update();
        if (!versionBumped) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        // 6) 提交后失效双方权限缓存
        projectPermissionService.evict(currentAccountId, projectId);
        projectPermissionService.evict(newOwnerAccountId, projectId);
        PmProject fresh = reloadProject(projectId);
        return PmProjectBizService.toVo(fresh != null ? fresh : project);
    }

    // ======================= 内部辅助 =======================

    /** 按成员记录 id 查本项目成员（受数据权限过滤：不可见或不属于该项目 → 404）。 */
    private PmProjectMember requireMemberOfProject(UUID projectId, UUID memberId) {
        PmProjectMember member = memberId == null ? null
                : pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ID.eq(memberId)));
        if (member == null || !Objects.equals(projectId, member.getProjectId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目成员不存在");
        }
        return member;
    }

    /** 查项目当前有效成员（account_id + project_id；逻辑删自动过滤 deleted=0）。 */
    private PmProjectMember findMember(UUID projectId, UUID accountId) {
        return pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(accountId)));
    }

    private PmProjectMember reloadMember(UUID memberId) {
        return pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ID.eq(memberId)));
    }

    private PmProject reloadProject(UUID projectId) {
        return pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
    }

    private SysRole findRoleById(UUID roleId) {
        return roleId == null ? null : sysRoleMapper.selectOneById(roleId);
    }

    /**
     * 校验并返回「可授予的项目角色」：{@code scope=project}、{@code status=1}、且不是 {@code project_owner}
     * （owner 只能经「转让 owner」变更，保证 owner 唯一）；不满足抛 400。
     */
    SysRole requireAssignableProjectRole(UUID roleId) {
        SysRole role = findRoleById(roleId);
        if (role == null || role.getId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "项目角色不存在");
        }
        if (!PermissionConstants.RoleScope.PROJECT.equals(role.getScope())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "只能使用项目角色（scope=project）");
        }
        if (!Integer.valueOf(1).equals(role.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "项目角色已停用，不可授予");
        }
        if (PmPermissionCodes.ROLE_PROJECT_OWNER.equals(role.getRoleCode())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不可直接授予 owner 角色，请使用转让 owner");
        }
        return role;
    }

    /** 按角色编码查有效固定项目角色（scope=project 且 status=1）；缺失 → 500 fail-closed。 */
    SysRole requireProjectRoleByCode(String roleCode) {
        SysRole role = sysRoleMapper.selectOneByQuery(QueryWrapper.create()
                .where(SYS_ROLE.ROLE_CODE.eq(roleCode))
                .and(SYS_ROLE.SCOPE.eq(PermissionConstants.RoleScope.PROJECT))
                .and(SYS_ROLE.STATUS.eq(1)));
        if (role == null || role.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "项目角色未初始化: " + roleCode);
        }
        return role;
    }

    /** 批量取成员角色编码（一次 IN 查询，避免 N+1）；返回 roleId → roleCode。 */
    private Map<UUID, String> roleCodes(List<PmProjectMember> members) {
        Map<UUID, String> result = new HashMap<>();
        if (members == null || members.isEmpty()) {
            return result;
        }
        Set<UUID> roleIds = new LinkedHashSet<>();
        for (PmProjectMember member : members) {
            if (member != null && member.getRoleId() != null) {
                roleIds.add(member.getRoleId());
            }
        }
        if (roleIds.isEmpty()) {
            return result;
        }
        List<SysRole> roles = sysRoleMapper.selectListByQuery(QueryWrapper.create()
                .where(SYS_ROLE.ID.in(roleIds)));
        if (roles != null) {
            for (SysRole role : roles) {
                if (role != null && role.getId() != null) {
                    result.put(role.getId(), role.getRoleCode());
                }
            }
        }
        return result;
    }

    /** 成员实体 → VO（响应不暴露 deleted/delete_time）。 */
    static PmProjectMemberVO toVo(PmProjectMember entity, String roleCode, String accountName) {
        if (entity == null) {
            return null;
        }
        return new PmProjectMemberVO(entity.getId(), entity.getProjectId(), entity.getAccountId(),
                entity.getRoleId(), roleCode, entity.getJoinedAt(), entity.getCreated(), entity.getCreatedBy(),
                entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion(), accountName);
    }
}
