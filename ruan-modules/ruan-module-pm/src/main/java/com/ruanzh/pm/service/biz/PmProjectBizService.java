package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.context.SystemContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskState;
import com.ruanzh.pm.entity.dto.DeletePmProjectReq;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmProjectQueryDto;
import com.ruanzh.pm.entity.dto.PmProjectUpdateDto;
import com.ruanzh.pm.entity.vo.PmProjectBriefVO;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.PmProjectService;
import com.ruanzh.pm.service.PmTaskStateService;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.util.PageUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.pm.entity.table.PmTaskStateTableDef.PM_TASK_STATE;
import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;
import static com.ruanzh.sys.entity.table.SysRoleTableDef.SYS_ROLE;

/**
 * 项目业务服务（{@code pm_project}，PM 技术设计 §6.1 / §6.6）。
 *
 * <p><b>创建项目</b>（{@code POST /api/pm/project}，系统域 {@code pm:project:create}，注解在 Controller 校验）：
 * 同一事务内 ① 写 {@code pm_project}；② 写 owner 成员（{@code pm_project_member.role_id} = 固定项目角色
 * {@code project_owner}，{@code role_id} 必须指向 {@code scope=project} 且 {@code status=1} 的角色）；
 * ③ 复制全局状态模板（{@code pm_task_state.project_id IS NULL} 的 11 个预设态）为项目覆盖行。
 * owner 唯一性由「创建者自动成为 owner」+ 成员唯一键 {@code uk_pm_member_dt} 保证。</p>
 *
 * <p><b>更新项目设置</b>（{@code PUT /api/pm/project/{id}}）：项目域 {@code pm:project:update} 或系统域
 * {@code pm:project:manage}；整体更新 {@code key/name/description/repoUrl/baseBranch}；{@code version}
 * 条件更新命中 0 行 → 409「数据已被其他用户修改，请刷新后重试」；改 key 时做未删项目内唯一性校验。</p>
 *
 * <p><b>删除项目</b>（{@code DELETE /api/pm/project/{id}}）：<b>仅 owner</b>（{@code role_code=project_owner}，
 * 不含 {@code project_admin} / {@code pm:project:manage}）；逻辑删（{@code deleted=1, delete_time=毫秒}）
 * 带 {@code version} 条件；子表保留不级联；删除后 afterCommit 清项目成员权限缓存；项目逻辑删后数据权限
 * 不可见（provider：{@code project_id IN (member) AND project_id IN (SELECT id FROM pm_project WHERE deleted=0)}）。</p>
 *
 * <p><b>数据权限</b>：列表/详情/单条更新删除均走 QueryWrapper + TableDef（{@code PmProjectScopeProvider}
 * 自动过滤：普通用户只见自己参与的项目，superAdmin / {@code pm:project:manage} 放行）。创建时的
 * KEY 唯一性探测需跨项目判断（普通创建者看不到他人项目），用 {@link SystemContext#callAsInternal} 的
 * 内部身份执行只返回「是否存在」的探测，不向用户返回任何其它项目数据。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmProjectBizService {

    /** 乐观锁冲突统一文案（与 GlobalExceptionHandler 的乐观锁 409 文案一致）。 */
    public static final String CONFLICT_MESSAGE = "数据已被其他用户修改，请刷新后重试";

    private final PmProjectService pmProjectService;
    private final PmProjectMapper pmProjectMapper;
    private final PmProjectMemberService pmProjectMemberService;
    private final PmTaskStateService pmTaskStateService;
    private final PmTaskStateMapper pmTaskStateMapper;
    private final SysRoleMapper sysRoleMapper;
    private final ProjectPermissionService projectPermissionService;
    private final PmProjectMemberMapper pmProjectMemberMapper;
    private final PmTaskMapper pmTaskMapper;

    /**
     * 创建项目（同事务：pm_project + owner 成员 + 复制全局状态模板为项目覆盖行）。
     *
     * @param dto 创建参数
     * @return 创建后的项目 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectVO create(PmProjectCreateDto dto) {
        UUID accountId = requireCurrentAccountId();
        String key = dto.key().trim();
        assertProjectKeyAvailable(key, null);

        // 1) 写 pm_project（numSeq=0 事务计数器；id 由 uuidV7 生成器生成）
        PmProject project = new PmProject();
        project.setKey(key);
        project.setName(dto.name().trim());
        project.setDescription(dto.description());
        project.setRepoUrl(dto.repoUrl());
        project.setBaseBranch(dto.baseBranch());
        project.setNumSeq(0);
        pmProjectService.save(project);
        if (project.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "创建项目失败");
        }

        // 2) 写 owner 成员：role_id 指向 scope=project 的固定 project_owner 角色（缺失 → 系统未初始化，fail-closed）
        SysRole ownerRole = findProjectOwnerRole();
        PmProjectMember owner = new PmProjectMember();
        owner.setProjectId(project.getId());
        owner.setAccountId(accountId);
        owner.setRoleId(ownerRole.getId());
        owner.setJoinedAt(LocalDateTime.now());
        pmProjectMemberService.save(owner);

        // 3) 复制全局状态模板（project_id IS NULL 的预设态）为项目覆盖行（同名 code 覆盖全局模板）
        copyGlobalStateTemplates(project.getId());

        // 4) 回读（拿 DB 生成的 created/updated 等）；成员已写 → 创建者自己可见该项目
        PmProject saved = reloadProject(project.getId());
        return toVoWithStats(saved != null ? saved : project);
    }

    /**
     * 我的项目列表（分页，项目维度数据权限自动过滤：普通用户仅自己参与的项目，superAdmin/管理码放行；
     * API Key 须传 projectId 且具备 pm:project:read）。
     *
     * @param queryDto 查询参数（keyword 模糊 name/key；pageNum/pageSize；projectId 可选筛选）
     * @return 项目分页
     */
    public Page<PmProjectVO> page(PmProjectQueryDto queryDto) {
        requireCurrentAccountId();
        PmProjectQueryDto query = queryDto != null ? queryDto : new PmProjectQueryDto(null, null, null, null);
        // API Key 请求须显式传 projectId 且持有 pm:project:read，web 空 projectId 维持原数据权限过滤
        projectPermissionService.requireApiKeyProjectRead(query.projectId(), PmPermissionCodes.PROJECT_READ);
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (query.projectId() != null) {
            // 传 projectId 时须为可见项目（项目成员 / superAdmin / pm:project:manage），否则 404
            projectPermissionService.requireVisibleProject(query.projectId());
            queryWrapper.and(PM_PROJECT.ID.eq(query.projectId()));
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            // MyBatis-Flex QueryColumn.like 自动包 %keyword% 两侧通配，此处传原始关键字（不要重复加 %）
            String kw = query.keyword().trim();
            queryWrapper.and(PM_PROJECT.NAME.like(kw).or(PM_PROJECT.KEY.like(kw)));
        }
        queryWrapper.orderBy(PM_PROJECT.UPDATED.desc(), PM_PROJECT.CREATED.desc(), PM_PROJECT.ID.desc());
        Page<PmProject> page = PageUtils.of(query.pageNum(), query.pageSize());
        Page<PmProject> result = pmProjectService.page(page, queryWrapper);
        List<PmProjectVO> records = result == null || result.getRecords() == null
                ? new ArrayList<>() : toVos(result.getRecords());
        Page<PmProjectVO> voPage = new Page<>(result == null ? 1 : result.getPageNumber(),
                result == null ? PageUtils.DEFAULT_PAGE_SIZE : result.getPageSize(),
                result == null ? 0L : result.getTotalRow());
        voPage.setRecords(records);
        return voPage;
    }

    /**
     * 我的可见项目（最小只读列表：{@code id/key/name/repoUrl/baseBranch}，不分页、不要求 projectId）。
     *
     * <p>用于 API Key 冷启动与 Web 登录态同口径获取「当前账户可见项目」：数据权限由
     * {@code PmProjectScopeProvider} 统一过滤（普通账户仅成员项目，superAdmin / {@code pm:project:manage}
     * 放行；API Key 请求须显式允许 {@code pm:project:manage} 才放行全量，否则回落成员项目维度），
     * 不暴露其他项目，也不提供任何写能力。入口系统域权限码为 {@code pm:module:access}，不额外要求
     * {@code pm:project:read}，与 Web 项目列表口径一致。</p>
     *
     * @return 当前账户可见项目的最小只读列表（按 updated/created/id 倒序）
     */
    public List<PmProjectBriefVO> listMyProjects() {
        requireCurrentAccountId();
        List<PmProject> projects = pmProjectMapper.selectListByQuery(QueryWrapper.create()
                .orderBy(PM_PROJECT.UPDATED.desc(), PM_PROJECT.CREATED.desc(), PM_PROJECT.ID.desc()));
        if (projects == null || projects.isEmpty()) {
            return List.of();
        }
        List<PmProjectBriefVO> result = new ArrayList<>(projects.size());
        for (PmProject project : projects) {
            if (project == null) {
                continue;
            }
            result.add(new PmProjectBriefVO(project.getId(), project.getKey(), project.getName(),
                    project.getRepoUrl(), project.getBaseBranch()));
        }
        return result;
    }

    /**
     * 项目详情（项目成员 / superAdmin / {@code pm:project:manage}；不可见/已删 → 404）。
     *
     * @param projectId 项目 ID
     * @return 项目 VO
     */
    public PmProjectVO detail(UUID projectId) {
        projectPermissionService.requireApiKeyProjectRead(projectId, PmPermissionCodes.PROJECT_READ);
        PmProject project = projectPermissionService.requireVisibleProject(projectId);
        return toVoWithStats(project);
    }

    /**
     * 修改项目设置（{@code pm:project:update} 或 {@code pm:project:manage}；{@code version} 条件更新，
     * 命中 0 行 → 409）。
     *
     * @param projectId 项目 ID
     * @param dto       更新参数（version 必填）
     * @return 更新后的项目 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmProjectVO update(UUID projectId, PmProjectUpdateDto dto) {
        requireProjectUpdatePermission(projectId);
        PmProject existing = pmProjectMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT.ID.eq(projectId)));
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见");
        }
        String key = dto.key().trim();
        if (!key.equals(existing.getKey())) {
            assertProjectKeyAvailable(key, projectId);
        }
        boolean updated = UpdateChain.of(PmProject.class)
                .set(PM_PROJECT.KEY, key)
                .set(PM_PROJECT.NAME, dto.name().trim())
                .set(PM_PROJECT.DESCRIPTION, dto.description())
                .set(PM_PROJECT.REPO_URL, dto.repoUrl())
                .set(PM_PROJECT.BASE_BRANCH, dto.baseBranch())
                .where(PM_PROJECT.ID.eq(projectId))
                .and(PM_PROJECT.VERSION.eq(dto.version()))
                .and(PM_PROJECT.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, CONFLICT_MESSAGE);
        }
        PmProject fresh = reloadProject(projectId);
        return toVoWithStats(fresh != null ? fresh : existing);
    }

    /**
     * 逻辑删项目（<b>仅 owner</b>：{@code role_code=project_owner}，不含 admin / {@code pm:project:manage}；
     * 子表保留不级联；{@code version} 条件命中 0 行 → 409；afterCommit 清项目成员权限缓存）。
     *
     * @param projectId 项目 ID
     * @param req       删除参数（version 必填）
     * @return true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(UUID projectId, DeletePmProjectReq req) {
        projectPermissionService.requireProjectOwner(projectId);
        boolean updated = UpdateChain.of(PmProject.class)
                .set(PM_PROJECT.DELETED, 1)
                .set(PM_PROJECT.DELETE_TIME, System.currentTimeMillis())
                .where(PM_PROJECT.ID.eq(projectId))
                .and(PM_PROJECT.VERSION.eq(req.version()))
                .and(PM_PROJECT.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, CONFLICT_MESSAGE);
        }
        // 项目逻辑删后：项目成员权限缓存 afterCommit 失效（项目不可见，缓存不能继续放行）
        projectPermissionService.evictByProject(projectId);
        return true;
    }

    // ======================= 内部辅助 =======================

    /**
     * 项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage} 判权：
     * 持有 {@code pm:project:manage}（superAdmin / 通配 {@code *} 或权限集合含该码）→ 放行但需项目可见（否则 404）；
     * 否则走项目域 {@code require(projectId, pm:project:update)}（非成员/项目不存在 → 404，成员无码 → 403）。
     */
    void requireProjectUpdatePermission(UUID projectId) {
        if (projectPermissionService.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE)) {
            // API Key 系统域绕过分支防绕过：管理码必须也在 key.allowedPermissionCodes 内
            projectPermissionService.requireApiKeyPermission(PmPermissionCodes.PROJECT_MANAGE);
            projectPermissionService.requireVisibleProject(projectId);
            return;
        }
        projectPermissionService.require(projectId, PmPermissionCodes.PROJECT_UPDATE);
    }

    /** 当前登录账户 ID；无快照/未登录 → 401（fail-closed）。 */
    private UUID requireCurrentAccountId() {
        var account = projectPermissionService.currentAccountOrNull();
        if (account == null || account.getId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或缺少登录账户快照");
        }
        return account.getId();
    }

    /**
     * 项目 KEY 未删项目内唯一性校验（跨项目探测，内部身份执行，只返回是否存在）：
     * 已存在（且不是 {@code excludeProjectId} 自身）→ 409「项目KEY已存在」。
     */
    private void assertProjectKeyAvailable(String key, UUID excludeProjectId) {
        Boolean exists = SystemContext.callAsInternal(() -> {
            QueryWrapper queryWrapper = QueryWrapper.create().where(PM_PROJECT.KEY.eq(key));
            if (excludeProjectId != null) {
                queryWrapper.and(PM_PROJECT.ID.ne(excludeProjectId));
            }
            return pmProjectMapper.selectOneByQuery(queryWrapper) != null;
        });
        if (Boolean.TRUE.equals(exists)) {
            throw new BusinessException(ErrorCode.CONFLICT, "项目KEY已存在: " + key);
        }
    }

    /** 固定项目角色 {@code project_owner}（scope=project 且 status=1）；缺失 fail-closed。 */
    private SysRole findProjectOwnerRole() {
        SysRole role = sysRoleMapper == null ? null : sysRoleMapper.selectOneByQuery(QueryWrapper.create()
                .where(SYS_ROLE.ROLE_CODE.eq(PmPermissionCodes.ROLE_PROJECT_OWNER))
                .and(SYS_ROLE.SCOPE.eq(PermissionConstants.RoleScope.PROJECT))
                .and(SYS_ROLE.STATUS.eq(1)));
        if (role == null || role.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "项目负责人角色未初始化");
        }
        return role;
    }

    /** 复制全局状态模板（project_id IS NULL 的预设态）为新建项目的覆盖行。 */
    private void copyGlobalStateTemplates(UUID projectId) {
        List<PmTaskState> templates = pmTaskStateMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_STATE.PROJECT_ID.isNull())
                .orderBy(PM_TASK_STATE.SORT_ORDER.asc(), PM_TASK_STATE.CODE.asc()));
        if (templates == null || templates.isEmpty()) {
            log.warn("[PM] 全局状态模板为空，项目未复制默认状态: projectId={}", projectId);
            return;
        }
        List<PmTaskState> copies = new ArrayList<>(templates.size());
        for (PmTaskState template : templates) {
            if (template == null) {
                continue;
            }
            PmTaskState copy = new PmTaskState();
            copy.setProjectId(projectId);
            copy.setCode(template.getCode());
            copy.setName(template.getName());
            copy.setColor(template.getColor());
            copy.setCategory(template.getCategory() == null ? PmStatus.CATEGORY_TODO : template.getCategory());
            copy.setSortOrder(template.getSortOrder() == null ? 0 : template.getSortOrder());
            copies.add(copy);
        }
        if (!copies.isEmpty()) {
            pmTaskStateService.saveBatch(copies);
        }
    }

    /** 回读项目（受项目维度数据权限过滤；创建者已写成员 → 可见）。 */
    private PmProject reloadProject(UUID projectId) {
        return pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
    }

    /**
     * 实体 → 基础 VO（不含成员数/任务数聚合；跨服务复用与单测口径）。
     *
     * @param entity 项目实体
     * @return 项目 VO（memberCount/taskCount 为 null）
     */
    static PmProjectVO toVo(PmProject entity) {
        if (entity == null) {
            return null;
        }
        return new PmProjectVO(entity.getId(), entity.getKey(), entity.getName(), entity.getDescription(),
                entity.getRepoUrl(), entity.getBaseBranch(), entity.getCreated(), entity.getCreatedBy(),
                entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion(), null, null);
    }

    /** 单项目 VO（带成员数/任务数聚合）。 */
    private PmProjectVO toVoWithStats(PmProject entity) {
        if (entity == null) {
            return null;
        }
        List<PmProjectVO> vos = toVos(List.of(entity));
        return vos.isEmpty() ? null : vos.get(0);
    }

    /** 项目实体列表 → VO 列表（批量聚合成员数与任务数，避免 N+1）。 */
    private List<PmProjectVO> toVos(List<PmProject> rows) {
        List<PmProjectVO> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        Set<UUID> projectIds = new LinkedHashSet<>();
        for (PmProject project : rows) {
            if (project != null && project.getId() != null) {
                projectIds.add(project.getId());
            }
        }
        Map<UUID, Integer> memberCounts = new HashMap<>();
        Map<UUID, Integer> taskCounts = new HashMap<>();
        if (!projectIds.isEmpty()) {
            List<PmProjectMember> members = pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                    .select(PM_PROJECT_MEMBER.PROJECT_ID)
                    .where(PM_PROJECT_MEMBER.PROJECT_ID.in(projectIds)));
            if (members != null) {
                for (PmProjectMember member : members) {
                    if (member != null && member.getProjectId() != null) {
                        memberCounts.merge(member.getProjectId(), 1, Integer::sum);
                    }
                }
            }
            List<PmTask> tasks = pmTaskMapper.selectListByQuery(QueryWrapper.create()
                    .select(PM_TASK.PROJECT_ID)
                    .where(PM_TASK.PROJECT_ID.in(projectIds)));
            if (tasks != null) {
                for (PmTask task : tasks) {
                    if (task != null && task.getProjectId() != null) {
                        taskCounts.merge(task.getProjectId(), 1, Integer::sum);
                    }
                }
            }
        }
        for (PmProject project : rows) {
            if (project == null) {
                continue;
            }
            result.add(new PmProjectVO(project.getId(), project.getKey(), project.getName(),
                    project.getDescription(), project.getRepoUrl(), project.getBaseBranch(),
                    project.getCreated(), project.getCreatedBy(), project.getUpdated(), project.getUpdatedBy(),
                    project.getVersion(), memberCounts.getOrDefault(project.getId(), 0),
                    taskCounts.getOrDefault(project.getId(), 0)));
        }
        return result;
    }
}
