package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmPlan;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.PmTaskCase;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.entity.dto.DeletePmTaskReq;
import com.ruanzh.pm.entity.dto.PmStandardEvidenceDto;
import com.ruanzh.pm.entity.dto.PmStandardStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskCaseItemDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskStandardItemDto;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskContextVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.entity.vo.PmTaskStateVO;
import com.ruanzh.pm.entity.vo.PmTaskVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskCaseService;
import com.ruanzh.pm.service.PmTaskService;
import com.ruanzh.pm.service.PmTaskStandardService;
import com.ruanzh.pm.util.PmTaskNoAllocator;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.util.PageUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.ruanzh.pm.entity.table.PmPlanTableDef.PM_PLAN;
import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.pm.entity.table.PmTaskStandardTableDef.PM_TASK_STANDARD;
import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;
import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

/**
 * 任务业务服务（{@code pm_task}，PM 技术设计 §4.2–§4.6 / §6.6 / §8.3.3）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/task/{id}}：任务本体视图（task + standards 含 cases + 项目/计划基础信息；
 *         API Key 请求另须 {@code pm:task:read}）；</li>
 *     <li>{@code GET /api/pm/task/{id}/context}：Agent 上下文包（复用同一装配器 + 最近 50 条活动 + 附件 +
 *         badCases + checklistBadCases；API Key 请求另须 {@code pm:task:read}）；</li>
 *     <li>{@code GET /api/pm/task}：任务列表（筛选项全部可空；不传 projectId 按项目数据权限过滤到「我参与的所有项目」；
 *         默认 updated desc 分页；API Key 请求须传 projectId 且具备 {@code pm:task:read}）；</li>
 *     <li>{@code POST /api/pm/task}：创建任务（{@code pm:task:create}；默认状态 {@code backlog}，须属于该项目
 *         生效状态集合——从 {@code pm_task_state} 数据推导，不写死状态名列表；{@code num} 由
 *         {@link PmTaskNoAllocator} 事务计数器分配；{@code reporterId}=当前账户；{@code projectId} 冗余到子表；
 *         同事务写初始标准/案例与一条 {@code operation=system} 活动）；</li>
 *     <li>{@code PUT /api/pm/task/{id}}：普通更新（{@code pm:task:edit}；带 {@code version}；可改
 *         title/description/type/priority/status/assigneeId/parentId/planId/estimate；写 {@code operation=edit}
 *         活动 metadata 记 {@code [{field,from,to}]}）；</li>
 *     <li>{@code DELETE /api/pm/task/{id}}：逻辑删（{@code pm:task:delete}；带 {@code version}；写活动；子任务不级联）；</li>
 *     <li>{@code PUT /api/pm/task/{id}/status}：改状态（{@code pm:task:edit}；未持有该码时任务执行人可凭
 *         {@code pm:task:verify} 推进自己被分派任务状态；状态自由编辑、无流程控制/无 DoD；校验生效状态集合 +
 *         {@code version}；写 {@code operation=edit} 活动 status from→to）；</li>
 *     <li>{@code POST /api/pm/task/{id}/comments-with-status}：评论+状态/标准（按动作判权
 *         {@code pm:task:comment}；状态流转 {@code pm:task:edit} 或任务执行人 + {@code pm:task:verify}；标准/证据
 *         {@code pm:task:verify}；同一事务校验/递增任务与标准，任一命中 0 行 → 409；evidence 挂
 *         {@code owner_type=standard}、attachmentIds 挂 {@code owner_type=activity}）。</li>
 * </ul>
 *
 * <p><b>默认 {@code project_member} 角色限制</b>（PRD §5.8.2 矩阵 / §8.3.3(2)）：assignee/创建者限制仅对默认
 * {@code project_member} 角色生效——编辑基础字段/以 {@code pm:task:edit} 改状态要求
 * {@code assignee=自己 或 reporter=自己}；仅持 {@code pm:task:verify} 的 {@code assignee} 可改自己被分派任务状态
 * （不看 reporter）；转派 {@code assigneeId}/调整 {@code parentId} 仅非默认成员（admin/owner/自定义角色）可做；
 * admin/owner 任意任务。</p>
 *
 * <p><b>按 id 操作顺序</b>：先按 id 查实体（受 {@code PmProjectScopeProvider} 过滤；不可见/已删 → 404）→
 * 再按实体 {@code projectId} 动态查项目域权限码 → 再条件更新（{@code UpdateChain} WHERE id + version + deleted=0，
 * 命中 0 行显式抛 409「数据已被其他用户修改，请刷新后重试」）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmTaskBizService {

    /**
     * 允许的子任务类型映射：PRD 契约常量，父子类型组合规则（epic→story→task→subtask；bug 可挂 task/story）。
     * 与 {@link #MAX_HIERARCHY_DEPTH} 同属 PRD 契约常量，非可配置表数据；通用枚举/状态名单仍从
     * {@code pm_task_state} 与 {@code PmStatus} 语义常量派生，不为 owner 追加写死名单。
     */
    private static final Map<String, Set<String>> ALLOWED_CHILD_TYPES = Map.of(
            PmStatus.TYPE_EPIC, Set.of(PmStatus.TYPE_STORY),
            PmStatus.TYPE_STORY, Set.of(PmStatus.TYPE_TASK, PmStatus.TYPE_BUG),
            PmStatus.TYPE_TASK, Set.of(PmStatus.TYPE_SUBTASK, PmStatus.TYPE_BUG));

    /** 任务父子层级最大深度（根=1，PRD 契约常量）。 */
    private static final int MAX_HIERARCHY_DEPTH = 4;

    private final PmTaskService pmTaskService;
    private final PmTaskMapper pmTaskMapper;
    private final PmTaskStandardService pmTaskStandardService;
    private final PmTaskCaseService pmTaskCaseService;
    private final PmTaskStandardMapper pmTaskStandardMapper;
    private final PmProjectMapper pmProjectMapper;
    private final PmPlanMapper pmPlanMapper;
    private final PmProjectMemberMapper pmProjectMemberMapper;
    private final PmTaskNoAllocator pmTaskNoAllocator;
    private final PmTaskStateBizService pmTaskStateBizService;
    private final PmTaskStandardBizService pmTaskStandardBizService;
    private final PmTaskActivityBizService pmTaskActivityBizService;
    private final PmTaskAttachmentBizService pmTaskAttachmentBizService;
    private final PmTaskActivityLog pmTaskActivityLog;
    private final PmTaskViewAssembler pmTaskViewAssembler;
    private final ProjectPermissionService projectPermissionService;
    private final PmTaskNotificationPublisher pmTaskNotificationPublisher;
    private final SysAccountMapper sysAccountMapper;

    // ======================= 查询 =======================

    /**
     * 任务本体视图（{@code GET /api/pm/task/{id}}）：项目成员可见（superAdmin / {@code pm:project:manage} 放行）。
     *
     * @param id 任务 ID
     * @return 任务本体视图
     */
    public PmTaskDetailVO detail(UUID id) {
        projectPermissionService.requireCurrentAccountId();
        PmTask task = requireTask(id);
        projectPermissionService.requireApiKeyProjectRead(task.getProjectId(), PmPermissionCodes.TASK_READ);
        PmProject project = projectPermissionService.requireVisibleProject(task.getProjectId());
        return pmTaskViewAssembler.assembleDetail(task, project);
    }

    /**
     * Agent 一次性上下文包（{@code GET /api/pm/task/{id}/context}）：与详情复用同一装配器。
     *
     * @param id 任务 ID
     * @return 任务上下文包
     */
    public PmTaskContextVO context(UUID id) {
        projectPermissionService.requireCurrentAccountId();
        PmTask task = requireTask(id);
        projectPermissionService.requireApiKeyProjectRead(task.getProjectId(), PmPermissionCodes.TASK_READ);
        PmProject project = projectPermissionService.requireVisibleProject(task.getProjectId());
        return pmTaskViewAssembler.assembleContext(task, project);
    }

    /**
     * 任务列表分页（{@code GET /api/pm/task}；筛选项全部可空；不传 projectId 按项目数据权限过滤到「我参与的所有项目」）。
     *
     * @param queryDto 查询参数（可空）
     * @return 任务分页（按 updated desc）
     */
    public Page<PmTaskVO> page(PmTaskQueryDto queryDto) {
        projectPermissionService.requireCurrentAccountId();
        PmTaskQueryDto query = queryDto != null ? queryDto
                : new PmTaskQueryDto(null, null, null, null, null, null, null, null, null, null);
        // API Key 请求须显式传 projectId 且持有 pm:task:read，web 维持原空筛选行为
        projectPermissionService.requireApiKeyProjectRead(query.projectId(), PmPermissionCodes.TASK_READ);
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (query.projectId() != null) {
            // 传入 projectId 时须为可见项目（项目成员 / superAdmin / pm:project:manage），否则 404
            projectPermissionService.requireVisibleProject(query.projectId());
            queryWrapper.and(PM_TASK.PROJECT_ID.eq(query.projectId()));
        }
        if (query.status() != null && !query.status().isBlank()) {
            queryWrapper.and(PM_TASK.STATUS.eq(query.status().trim()));
        }
        if (query.type() != null && !query.type().isBlank()) {
            queryWrapper.and(PM_TASK.TYPE.eq(query.type().trim()));
        }
        if (query.assigneeId() != null) {
            queryWrapper.and(PM_TASK.ASSIGNEE_ID.eq(query.assigneeId()));
        }
        if (query.reporterId() != null) {
            queryWrapper.and(PM_TASK.REPORTER_ID.eq(query.reporterId()));
        }
        if (query.parentId() != null) {
            queryWrapper.and(PM_TASK.PARENT_ID.eq(query.parentId()));
        }
        if (query.planId() != null) {
            queryWrapper.and(PM_TASK.PLAN_ID.eq(query.planId()));
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            String kw = query.keyword().trim();
            queryWrapper.and(PM_TASK.TITLE.like(kw).or(PM_TASK.DESCRIPTION.like(kw)));
        }
        queryWrapper.orderBy(PM_TASK.UPDATED.desc(), PM_TASK.ID.desc());
        Page<PmTask> page = PageUtils.of(query.pageNum(), query.pageSize());
        Page<PmTask> result = pmTaskService.page(page, queryWrapper);
        List<PmTask> rows = result != null && result.getRecords() != null ? result.getRecords() : List.of();
        Map<UUID, String> projectKeys = projectKeysOf(rows);
        List<PmTaskVO> records = toEnrichedVos(rows, projectKeys);
        Page<PmTaskVO> voPage = new Page<>(result == null ? PageUtils.DEFAULT_PAGE_NUM : result.getPageNumber(),
                result == null ? PageUtils.DEFAULT_PAGE_SIZE : result.getPageSize(),
                result == null ? 0L : result.getTotalRow());
        voPage.setRecords(records);
        return voPage;
    }

    // ======================= 创建 / 更新 / 删除 / 改状态 =======================

    /**
     * 创建任务（{@code POST /api/pm/task}，项目域 {@code pm:task:create}）。
     *
     * @param dto 创建参数
     * @return 创建后的任务 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskVO create(PmTaskCreateDto dto) {
        UUID accountId = projectPermissionService.requireCurrentAccountId();
        UUID projectId = dto.projectId();
        projectPermissionService.require(projectId, PmPermissionCodes.TASK_CREATE);
        PmProject project = projectPermissionService.requireVisibleProject(projectId);

        String status = dto.status() == null || dto.status().isBlank()
                ? PmStatus.BACKLOG : dto.status().trim();
        assertStatusEffective(projectId, status);
        validateParent(projectId, null, dto.parentId(), dto.type().trim());
        validatePlan(projectId, dto.planId());
        validateAssignee(projectId, dto.assigneeId());

        // 任务编号：pm_project.num_seq 事务计数器（同事务；唯一键兜底）
        int num = pmTaskNoAllocator.allocate(projectId);

        PmTask task = new PmTask();
        task.setProjectId(projectId);
        task.setNum(num);
        task.setType(dto.type().trim());
        task.setTitle(dto.title().trim());
        task.setDescription(dto.description());
        task.setStatus(status);
        task.setPriority(dto.priority() == null ? PmStatus.PRIORITY_DEFAULT : dto.priority());
        task.setAssigneeId(dto.assigneeId());
        task.setReporterId(accountId);
        task.setParentId(dto.parentId());
        task.setPlanId(dto.planId());
        task.setEstimate(dto.estimate());
        pmTaskService.save(task);
        if (task.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "创建任务失败");
        }

        // 初始验收标准/测试案例（同事务；projectId 冗余到子表）
        if (dto.standards() != null) {
            for (PmTaskStandardItemDto standardItem : dto.standards()) {
                if (standardItem == null) {
                    continue;
                }
                PmTaskStandard standard = new PmTaskStandard();
                standard.setProjectId(projectId);
                standard.setTaskId(task.getId());
                standard.setContent(standardItem.content().trim());
                standard.setStatus(PmStatus.PENDING);
                pmTaskStandardService.save(standard);
                if (standardItem.cases() != null) {
                    for (PmTaskCaseItemDto caseItem : standardItem.cases()) {
                        if (caseItem == null) {
                            continue;
                        }
                        PmTaskCase taskCase = new PmTaskCase();
                        taskCase.setProjectId(projectId);
                        taskCase.setStandardId(standard.getId());
                        taskCase.setContent(caseItem.content().trim());
                        taskCase.setStatus(PmStatus.PENDING);
                        pmTaskCaseService.save(taskCase);
                    }
                }
            }
        }

        // 创建写一条 operation=system 活动（记录创建事实）；带执行人时发布指派通知
        pmTaskActivityLog.appendSystem(task.getId(), projectId, "创建任务", null);
        if (task.getAssigneeId() != null) {
            pmTaskNotificationPublisher.publishAssigned(task, accountId);
        }

        PmTask saved = reloadTask(task.getId());
        return toEnrichedVo(saved != null ? saved : task, project.getKey());
    }

    /**
     * 普通更新任务（{@code PUT /api/pm/task/{id}}，项目域 {@code pm:task:edit}；带 {@code version}）。
     *
     * @param id  任务 ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的任务 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskVO update(UUID id, PmTaskUpdateDto dto) {
        PmTask existing = requireTask(id);
        UUID projectId = existing.getProjectId();
        projectPermissionService.require(projectId, PmPermissionCodes.TASK_EDIT);
        UUID accountId = projectPermissionService.requireCurrentAccountId();
        assertCanEditTask(existing, accountId, projectId);

        String title = dto.title().trim();
        String description = dto.description();
        String type = dto.type().trim();
        int priority = dto.priority() == null
                ? (existing.getPriority() == null ? PmStatus.PRIORITY_DEFAULT : existing.getPriority())
                : dto.priority();
        String status = dto.status() == null || dto.status().isBlank()
                ? existing.getStatus() : dto.status().trim();
        UUID assigneeId = dto.assigneeId();
        UUID parentId = dto.parentId();
        UUID planId = dto.planId();
        Integer estimate = dto.estimate();

        boolean assigneeChanged = !Objects.equals(existing.getAssigneeId(), assigneeId);
        boolean parentChanged = !Objects.equals(existing.getParentId(), parentId);
        if (assigneeChanged || parentChanged) {
            assertCanReassign(projectId, accountId);
        }
        if (!Objects.equals(status, existing.getStatus())) {
            assertStatusEffective(projectId, status);
        }
        if (parentChanged || !Objects.equals(existing.getType(), type)) {
            // 父任务变化或类型变化都要复核父任务类型组合/防环/深度
            validateParent(projectId, id, parentId, type);
            if (parentChanged && parentId != null) {
                assertSubtreeDepthAllowed(id, parentId);
            }
        }
        if (planId != null && !planId.equals(existing.getPlanId())) {
            validatePlan(projectId, planId);
        }
        if (assigneeId != null && !assigneeId.equals(existing.getAssigneeId())) {
            validateAssignee(projectId, assigneeId);
        }

        // 变更 diff（metadata 记 {field,from,to}；一次改多字段记多条）
        List<PmTaskActivityLog.FieldChange> changes = new ArrayList<>();
        addChange(changes, "title", existing.getTitle(), title);
        addChange(changes, "description", existing.getDescription(), description);
        addChange(changes, "type", existing.getType(), type);
        addChange(changes, "priority", str(existing.getPriority()), str(priority));
        addChange(changes, "status", existing.getStatus(), status);
        addChange(changes, "assigneeId", str(existing.getAssigneeId()), str(assigneeId));
        addChange(changes, "parentId", str(existing.getParentId()), str(parentId));
        addChange(changes, "planId", str(existing.getPlanId()), str(planId));
        addChange(changes, "estimate", str(existing.getEstimate()), str(estimate));

        boolean updated = UpdateChain.of(PmTask.class)
                .set(PM_TASK.TITLE, title)
                .set(PM_TASK.DESCRIPTION, description)
                .set(PM_TASK.TYPE, type)
                .set(PM_TASK.PRIORITY, priority)
                .set(PM_TASK.STATUS, status)
                .set(PM_TASK.ASSIGNEE_ID, assigneeId)
                .set(PM_TASK.PARENT_ID, parentId)
                .set(PM_TASK.PLAN_ID, planId)
                .set(PM_TASK.ESTIMATE, estimate)
                .where(PM_TASK.ID.eq(id))
                .and(PM_TASK.VERSION.eq(dto.version()))
                .and(PM_TASK.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        if (!changes.isEmpty()) {
            pmTaskActivityLog.append(id, projectId, PmStatus.OP_EDIT, null,
                    PmTaskActivityLog.editMetadata(changes), null, null);
            publishUpdateNotification(existing, title, status, assigneeId, accountId, changes);
        }
        PmTask fresh = reloadTask(id);
        return toEnrichedVo(fresh != null ? fresh : existing, projectKeyOf(projectId));
    }

    /**
     * 改状态（{@code PUT /api/pm/task/{id}/status}，项目域 {@code pm:task:edit} 或任务执行人 + {@code pm:task:verify}；
     * 带 {@code version}）。
     *
     * <p>状态自由编辑、无流程控制/无 DoD 门禁；校验 {@code status} 属于该项目生效状态集合；
     * 写 {@code operation=edit} 活动（metadata 记 status from→to）。</p>
     *
     * @param id  任务 ID
     * @param dto 改状态参数（status、version 必填）
     * @return 更新后的任务 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskVO changeStatus(UUID id, PmTaskStatusUpdateDto dto) {
        projectPermissionService.requireApiKeySnapshot();
        PmTask existing = requireTask(id);
        UUID projectId = existing.getProjectId();
        UUID accountId = projectPermissionService.requireCurrentAccountId();
        requireStatusChangePermission(existing, accountId, projectId);
        String status = dto.status().trim();
        assertStatusEffective(projectId, status);
        String note = dto.note() == null || dto.note().isBlank() ? null : dto.note();
        if (status.equals(existing.getStatus())) {
            // 状态未变化：不写字段更新；有备注则记一条评论活动
            if (note != null) {
                PmTaskActivity commentActivity = pmTaskActivityLog.append(id, projectId, PmStatus.OP_COMMENT, note, null,
                        dto.sessionId(), dto.model());
                if (commentActivity != null && commentActivity.getId() != null) {
                    pmTaskNotificationPublisher.publishCommented(existing, accountId, commentActivity.getId());
                }
            }
            return toEnrichedVo(existing, projectKeyOf(projectId));
        }
        boolean updated = UpdateChain.of(PmTask.class)
                .set(PM_TASK.STATUS, status)
                .where(PM_TASK.ID.eq(id))
                .and(PM_TASK.VERSION.eq(dto.version()))
                .and(PM_TASK.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        pmTaskActivityLog.append(id, projectId, PmStatus.OP_EDIT, note,
                PmTaskActivityLog.editMetadata(List.of(
                        new PmTaskActivityLog.FieldChange("status", existing.getStatus(), status))),
                dto.sessionId(), dto.model());
        PmTask notificationTask = notificationSnapshot(existing, existing.getTitle(), status,
                existing.getAssigneeId(), nextVersion(existing));
        Map<String, String> statusLabels = stateLabels(projectId, existing.getStatus(), status);
        pmTaskNotificationPublisher.publishStatusChanged(notificationTask, accountId,
                existing.getStatus(), status,
                statusLabels.get(existing.getStatus()), statusLabels.get(status));
        PmTask fresh = reloadTask(id);
        return toEnrichedVo(fresh != null ? fresh : existing, projectKeyOf(projectId));
    }

    /**
     * 逻辑删任务（{@code DELETE /api/pm/task/{id}}，项目域 {@code pm:task:delete}；带 {@code version}）。
     *
     * <p>活动流保留；子任务不级联删（需显式处理）。写 {@code operation=edit} 活动（deleted 0→1）。</p>
     *
     * <p><b>时钟口径（非阻断）</b>：PM 逻辑删的 {@code delete_time} 取应用时钟
     * {@code System.currentTimeMillis()}（毫秒），V1–V27 既有表逻辑删取 DB 时钟
     * {@code ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3))*1000)}；同库跨来源比较时需留意口径差异，
     * 两者均为 13 位毫秒整数且业务唯一键以 {@code delete_time} 区分 active 行（0）与历史行。</p>
     *
     * @param id  任务 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(UUID id, DeletePmTaskReq req) {
        PmTask existing = requireTask(id);
        UUID projectId = existing.getProjectId();
        projectPermissionService.require(projectId, PmPermissionCodes.TASK_DELETE);
        boolean updated = UpdateChain.of(PmTask.class)
                .set(PM_TASK.DELETED, 1)
                .set(PM_TASK.DELETE_TIME, System.currentTimeMillis())
                .where(PM_TASK.ID.eq(id))
                .and(PM_TASK.VERSION.eq(req.version()))
                .and(PM_TASK.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        pmTaskActivityLog.append(id, projectId, PmStatus.OP_EDIT, "删除任务",
                PmTaskActivityLog.editMetadata(List.of(
                        new PmTaskActivityLog.FieldChange("deleted", "0", "1"))), null, null);
        return true;
    }

    // ======================= 评论 + 状态/标准 =======================

    /**
     * 评论+状态/标准（{@code POST /api/pm/task/{id}/comments-with-status}）：一步完成评论 + 可选改状态 +
     * 可选勾选验收标准 + 可选验收证据；同一事务，任一条件更新命中 0 行 → 409 并整体回滚。
     *
     * @param id  任务 ID
     * @param dto 组合参数
     * @return 更新后的任务本体视图
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskDetailVO commentWithStatus(UUID id, PmTaskCommentWithStatusDto dto) {
        projectPermissionService.requireApiKeySnapshot();
        PmTask task = requireTask(id);
        UUID projectId = task.getProjectId();
        UUID accountId = projectPermissionService.requireCurrentAccountId();

        String note = dto.note() == null || dto.note().isBlank() ? null : dto.note();
        List<UUID> attachmentIds = dto.attachmentIds() == null ? List.of() : dto.attachmentIds();
        List<PmStandardEvidenceDto> evidence = dto.evidence() == null ? List.of() : dto.evidence();
        List<PmStandardStatusUpdateDto> standards = dto.standards() == null ? List.of() : dto.standards();
        String status = dto.status() == null || dto.status().isBlank() ? null : dto.status().trim();

        boolean hasComment = note != null || !attachmentIds.isEmpty();
        boolean hasStatus = status != null;
        boolean hasStandards = !standards.isEmpty();
        boolean hasEvidence = !evidence.isEmpty();
        if (!hasComment && !hasStatus && !hasStandards && !hasEvidence) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "至少提供评论、附件、状态、验收标准或证据之一");
        }
        // 按动作判权（项目域码动态查）：评论 → pm:task:comment；改状态 → pm:task:edit 或执行人 + pm:task:verify；
        // 标准/证据 → pm:task:verify
        if (hasComment) {
            projectPermissionService.require(projectId, PmPermissionCodes.TASK_COMMENT);
        }
        if (hasStatus) {
            requireStatusChangePermission(task, accountId, projectId);
            if (dto.version() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "修改状态时必须提供版本号 version");
            }
            assertStatusEffective(projectId, status);
        }
        if (hasStandards || hasEvidence) {
            projectPermissionService.require(projectId, PmPermissionCodes.TASK_VERIFY);
        }
        for (PmStandardEvidenceDto evidenceItem : evidence) {
            if (evidenceItem == null || evidenceItem.standardId() == null || evidenceItem.fileId() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验收证据必须包含 standardId 与 fileId");
            }
            requireStandardOfTask(id, evidenceItem.standardId());
        }
        for (PmStandardStatusUpdateDto standardItem : standards) {
            if (standardItem == null || standardItem.id() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验收标准ID不能为空");
            }
            requireStandardOfTask(id, standardItem.id());
        }

        // 1) 改状态（顶层 version = pm_task.version；命中 0 行 → 409）
        boolean statusChanged = hasStatus && !status.equals(task.getStatus());
        if (statusChanged) {
            boolean statusUpdated = UpdateChain.of(PmTask.class)
                    .set(PM_TASK.STATUS, status)
                    .where(PM_TASK.ID.eq(id))
                    .and(PM_TASK.VERSION.eq(dto.version()))
                    .and(PM_TASK.DELETED.eq(0))
                    .update();
            if (!statusUpdated) {
                throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
            }
            pmTaskActivityLog.append(id, projectId, PmStatus.OP_EDIT, null,
                    PmTaskActivityLog.editMetadata(List.of(
                            new PmTaskActivityLog.FieldChange("status", task.getStatus(), status))),
                    dto.sessionId(), dto.model());
        }
        // 2) 验收标准状态勾选（每项 version = pm_task_standard.version；命中 0 行 → 409，写 edit 活动）
        if (hasStandards) {
            pmTaskStandardBizService.applyStatuses(id, projectId, standards, dto.sessionId(), dto.model());
        }
        // 3) 验收证据（owner_type=standard，owner_id=standardId；每项写 operation=attachment 活动）
        if (hasEvidence) {
            for (PmStandardEvidenceDto evidenceItem : evidence) {
                pmTaskAttachmentBizService.linkFiles(projectId, PmStatus.OWNER_STANDARD,
                        evidenceItem.standardId(), List.of(evidenceItem.fileId()));
                String fileName = pmTaskAttachmentBizService.fileNameOf(evidenceItem.fileId());
                pmTaskActivityLog.append(id, projectId, PmStatus.OP_ATTACHMENT, null,
                        PmTaskActivityLog.attachmentMetadata(PmStatus.OWNER_STANDARD, evidenceItem.standardId(),
                                fileName), dto.sessionId(), dto.model());
            }
        }
        // 4) 评论（operation=comment）+ 附件（owner_type=activity，owner_id=该评论活动 id）
        PmTaskActivity commentActivity = null;
        if (hasComment) {
            commentActivity = pmTaskActivityLog.append(id, projectId, PmStatus.OP_COMMENT, note, null,
                    dto.sessionId(), dto.model());
            if (!attachmentIds.isEmpty()) {
                pmTaskAttachmentBizService.linkFiles(projectId, PmStatus.OWNER_ACTIVITY, commentActivity.getId(),
                        attachmentIds);
            }
        }
        PmTask notificationTask = notificationSnapshot(task, task.getTitle(),
                statusChanged ? status : task.getStatus(), task.getAssigneeId(),
                statusChanged ? nextVersion(task) : task.getVersion());
        if (statusChanged) {
            Map<String, String> statusLabels = stateLabels(projectId, task.getStatus(), status);
            pmTaskNotificationPublisher.publishStatusChanged(notificationTask, accountId,
                    task.getStatus(), status,
                    statusLabels.get(task.getStatus()), statusLabels.get(status));
        }
        if (commentActivity != null && commentActivity.getId() != null) {
            pmTaskNotificationPublisher.publishCommented(notificationTask, accountId, commentActivity.getId());
        }
        PmTask fresh = reloadTask(id);
        PmProject project = projectPermissionService.requireVisibleProject(projectId);
        return pmTaskViewAssembler.assembleDetail(fresh != null ? fresh : task, project);
    }

    // ======================= 权限/校验辅助 =======================

    /**
     * 普通更新的通知归类：同一请求多字段同时变化时只发一条，优先级
     * 指派/转派 &gt; 状态变更 &gt; 普通编辑，避免同一操作双发。
     */
    private void publishUpdateNotification(PmTask existing, String title, String status, UUID assigneeId,
                                           UUID accountId, List<PmTaskActivityLog.FieldChange> changes) {
        boolean assigneeChanged = !Objects.equals(existing.getAssigneeId(), assigneeId);
        boolean statusChanged = !Objects.equals(existing.getStatus(), status);
        List<String> editedFields = new ArrayList<>();
        for (PmTaskActivityLog.FieldChange change : changes) {
            boolean assigned = "assigneeId".equals(change.field()) && assigneeChanged && assigneeId != null;
            if (!assigned && !"status".equals(change.field())) {
                editedFields.add(change.field());
            }
        }
        PmTask notificationTask = notificationSnapshot(existing, title, status, assigneeId, nextVersion(existing));
        if (assigneeChanged && assigneeId != null) {
            pmTaskNotificationPublisher.publishAssigned(notificationTask, accountId);
        } else if (statusChanged) {
            Map<String, String> statusLabels = stateLabels(existing.getProjectId(),
                    existing.getStatus(), status);
            pmTaskNotificationPublisher.publishStatusChanged(notificationTask, accountId,
                    existing.getStatus(), status,
                    statusLabels.get(existing.getStatus()), statusLabels.get(status));
        } else if (!editedFields.isEmpty()) {
            pmTaskNotificationPublisher.publishEdited(notificationTask, accountId, editedFields);
        }
    }

    /** 通知用任务快照：接收人和文案均取本次写操作后的值，不修改已加载实体。 */
    private static PmTask notificationSnapshot(PmTask base, String title, String status, UUID assigneeId,
                                               Long version) {
        PmTask snapshot = new PmTask();
        snapshot.setId(base.getId());
        snapshot.setProjectId(base.getProjectId());
        snapshot.setNum(base.getNum());
        snapshot.setTitle(title);
        snapshot.setStatus(status);
        snapshot.setAssigneeId(assigneeId);
        snapshot.setReporterId(base.getReporterId());
        snapshot.setVersion(version);
        return snapshot;
    }

    private static Long nextVersion(PmTask task) {
        return (task.getVersion() == null ? 0L : task.getVersion()) + 1L;
    }

    /**
     * 一次解析状态 code → 项目生效状态显示名；解析失败只记 warn 并回退 code，
     * 不影响主业务结果。
     */
    private Map<String, String> stateLabels(UUID projectId, String... codes) {
        Map<String, String> labels = new HashMap<>();
        try {
            List<PmTaskStateVO> effective = pmTaskStateBizService.effectiveStates(projectId);
            if (effective != null) {
                for (PmTaskStateVO state : effective) {
                    if (state != null && state.code() != null) {
                        labels.putIfAbsent(state.code(), state.name() == null ? state.code() : state.name());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[PM通知] 解析状态显示名失败，回退状态 code: projectId={}", projectId, e);
        }
        if (codes != null) {
            for (String code : codes) {
                if (code != null) {
                    labels.putIfAbsent(code, code);
                }
            }
        }
        return labels;
    }

    /**
     * 状态推进权限：完整编辑权限（{@code pm:task:edit}）保持既有口径；未持有该码时，
     * 允许任务执行人（{@code assigneeId=当前账户}）凭 {@code pm:task:verify} 推进自己分派任务的状态。
     *
     * <p>API Key 请求两条路径均先受 key 侧 {@code allowedPermissionCodes} 上限约束（超管 {@code *} 不穿透）；
     * 仅放开状态字段，不放开 {@code PUT /api/pm/task/{id}} 等其他字段编辑。执行人校验在回退路径强制生效，
     * 避免自定义角色借 {@code pm:task:verify} 修改他人任务状态。</p>
     *
     * @param task      任务实体
     * @param accountId 当前账户 ID
     * @param projectId 项目 ID
     */
    private void requireStatusChangePermission(PmTask task, UUID accountId, UUID projectId) {
        boolean apiKeyRequest = ApiKeyIdentity.isApiKeyRequest();
        projectPermissionService.requireApiKeySnapshot();
        ApiKeyIdentity identity = apiKeyRequest ? ApiKeyIdentity.current() : null;
        Set<String> codes = projectPermissionService.permissionsOf(accountId, projectId);
        if (codes == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员");
        }
        boolean canEdit = codes.contains(PmPermissionCodes.TASK_EDIT)
                && (!apiKeyRequest || identity.allows(PmPermissionCodes.TASK_EDIT));
        if (canEdit) {
            assertCanEditTask(task, accountId, projectId);
            return;
        }
        boolean canVerifyOwnStatus = codes.contains(PmPermissionCodes.TASK_VERIFY)
                && (!apiKeyRequest || identity.allows(PmPermissionCodes.TASK_VERIFY))
                && accountId.equals(task.getAssigneeId());
        if (canVerifyOwnStatus) {
            return;
        }
        if (apiKeyRequest
                && !identity.allows(PmPermissionCodes.TASK_EDIT)
                && !identity.allows(PmPermissionCodes.TASK_VERIFY)) {
            throw ApiKeyAuthException.forbidden("API Key 无此接口权限码: "
                    + PmPermissionCodes.TASK_EDIT + " 或 " + PmPermissionCodes.TASK_VERIFY);
        }
        throw new BusinessException(ErrorCode.FORBIDDEN,
                "无项目权限: " + PmPermissionCodes.TASK_EDIT
                        + " 或（任务执行人 + " + PmPermissionCodes.TASK_VERIFY + "）");
    }

    /**
     * 默认 {@code project_member} 角色限制：编辑基础字段/改状态要求 assignee=自己 或 reporter=自己
     * （admin/owner/自定义角色按权限码判、无额外限制）。
     */
    private void assertCanEditTask(PmTask task, UUID accountId, UUID projectId) {
        if (!isDefaultMember(projectId, accountId)) {
            return;
        }
        if (!accountId.equals(task.getAssigneeId()) && !accountId.equals(task.getReporterId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅任务执行人或创建者可编辑该任务");
        }
    }

    /** 默认 {@code project_member} 角色不能转派 assignee / 调整 parent（转派与层级仅 admin/owner）。 */
    private void assertCanReassign(UUID projectId, UUID accountId) {
        if (isDefaultMember(projectId, accountId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅项目负责人/管理员可转派任务或调整父任务");
        }
    }

    private boolean isDefaultMember(UUID projectId, UUID accountId) {
        return PmPermissionCodes.ROLE_PROJECT_MEMBER.equals(
                projectPermissionService.roleCodeOf(accountId, projectId));
    }

    /** 校验状态 code 属于该项目生效状态集合（全局模板 + 项目覆盖，数据推导；不写死列表）。 */
    private void assertStatusEffective(UUID projectId, String status) {
        List<PmTaskStateVO> effective = pmTaskStateBizService.effectiveStates(projectId);
        if (effective != null) {
            for (PmTaskStateVO state : effective) {
                if (state != null && status.equals(state.code())) {
                    return;
                }
            }
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "状态code无效（不在该项目生效状态集合内）: " + status);
    }

    /** 校验父任务：同项目、防环、类型组合、层级深度 ≤4（新建时 selfId 为 null）。 */
    private void validateParent(UUID projectId, UUID selfId, UUID parentId, String childType) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(selfId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "父任务不能是任务自身");
        }
        PmTask parent = pmTaskMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK.ID.eq(parentId)));
        if (parent == null || !projectId.equals(parent.getProjectId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "父任务不存在或不属于该项目");
        }
        Set<String> allowedChildren = ALLOWED_CHILD_TYPES.get(parent.getType());
        if (allowedChildren == null || !allowedChildren.contains(childType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "父任务类型 " + parent.getType() + " 不允许挂子任务类型 " + childType);
        }
        // 从 parent 向上走：防环（不能经过 self）+ 计算 parent 深度
        int parentDepth = 1;
        Set<UUID> visited = new HashSet<>();
        PmTask cursor = parent;
        while (cursor != null && cursor.getParentId() != null) {
            UUID nextId = cursor.getParentId();
            if (selfId != null && selfId.equals(nextId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "父任务不能是当前任务的后代（会形成环）");
            }
            if (!visited.add(nextId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "任务层级存在环");
            }
            PmTask next = pmTaskMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK.ID.eq(nextId)));
            if (next == null) {
                break;
            }
            parentDepth++;
            cursor = next;
            if (parentDepth > MAX_HIERARCHY_DEPTH) {
                break;
            }
        }
        if (parentDepth + 1 > MAX_HIERARCHY_DEPTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务层级深度不能超过 " + MAX_HIERARCHY_DEPTH);
        }
    }

    /** 更新父任务时：当前任务子树深度 + 新父深度不得超过 4 层。 */
    private void assertSubtreeDepthAllowed(UUID selfId, UUID newParentId) {
        int height = subtreeHeight(selfId, new HashSet<>());
        int parentDepth = 1;
        Set<UUID> visited = new HashSet<>();
        PmTask cursor = pmTaskMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK.ID.eq(newParentId)));
        while (cursor != null && cursor.getParentId() != null) {
            if (!visited.add(cursor.getParentId())) {
                break;
            }
            PmTask next = pmTaskMapper.selectOneByQuery(QueryWrapper.create()
                    .where(PM_TASK.ID.eq(cursor.getParentId())));
            if (next == null) {
                break;
            }
            parentDepth++;
            cursor = next;
        }
        if (parentDepth + height > MAX_HIERARCHY_DEPTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务层级深度不能超过 " + MAX_HIERARCHY_DEPTH);
        }
    }

    /** 子树高度（自身=1）：children 查询受项目数据权限过滤。 */
    private int subtreeHeight(UUID taskId, Set<UUID> visited) {
        if (!visited.add(taskId)) {
            return 1;
        }
        List<PmTask> children = pmTaskMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK.PARENT_ID.eq(taskId)));
        int height = 1;
        if (children != null) {
            for (PmTask child : children) {
                if (child != null && child.getId() != null) {
                    height = Math.max(height, 1 + subtreeHeight(child.getId(), visited));
                }
            }
        }
        return height;
    }

    private void validatePlan(UUID projectId, UUID planId) {
        if (planId == null) {
            return;
        }
        PmPlan plan = pmPlanMapper.selectOneByQuery(QueryWrapper.create().where(PM_PLAN.ID.eq(planId)));
        if (plan == null || !projectId.equals(plan.getProjectId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "计划不存在或不属于该项目");
        }
    }

    private void validateAssignee(UUID projectId, UUID assigneeId) {
        if (assigneeId == null) {
            return;
        }
        PmProjectMember member = pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(assigneeId)));
        if (member == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "执行人必须是项目成员");
        }
    }

    /** 按 id 加载任务（受项目数据权限过滤；不可见/已删 → 404）。 */
    private PmTask requireTask(UUID id) {
        PmTask task = id == null ? null
                : pmTaskMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK.ID.eq(id)));
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "任务不存在");
        }
        return task;
    }

    private PmTask reloadTask(UUID id) {
        return pmTaskMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK.ID.eq(id)));
    }

    private void requireStandardOfTask(UUID taskId, UUID standardId) {
        PmTaskStandard standard = pmTaskStandardMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_TASK_STANDARD.ID.eq(standardId)));
        if (standard == null || !taskId.equals(standard.getTaskId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验收标准不存在: " + standardId);
        }
    }

    /**
     * 单条任务 VO 聚合填充（复用列表批量逻辑，避免两套口径）。
     *
     * @param task       任务实体
     * @param projectKey 项目 KEY（可空）
     * @return 带聚合展示字段的任务 VO
     */
    private PmTaskVO toEnrichedVo(PmTask task, String projectKey) {
        if (task == null) {
            return null;
        }
        Map<UUID, String> keys = new HashMap<>();
        if (task.getProjectId() != null && projectKey != null) {
            keys.put(task.getProjectId(), projectKey);
        }
        List<PmTaskVO> vos = toEnrichedVos(List.of(task), keys);
        return vos.isEmpty() ? null : vos.get(0);
    }

    /**
     * 任务列表 VO 批量聚合（避免 N+1）：验收标准进度（总数/通过数）、执行人显示名（昵称优先）、
     * 项目生效状态字典的展示名/颜色/语义分类（状态字典项目级动态配置，不硬编码）。
     *
     * @param rows        任务实体列表
     * @param projectKeys 项目 ID → 项目 KEY
     * @return 带聚合展示字段的任务 VO 列表
     */
    private List<PmTaskVO> toEnrichedVos(List<PmTask> rows, Map<UUID, String> projectKeys) {
        List<PmTaskVO> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        Map<UUID, String> keys = projectKeys == null ? Map.of() : projectKeys;
        Set<UUID> taskIds = new LinkedHashSet<>();
        Set<UUID> assigneeIds = new LinkedHashSet<>();
        Set<UUID> projectIds = new LinkedHashSet<>();
        for (PmTask task : rows) {
            if (task == null) {
                continue;
            }
            if (task.getId() != null) {
                taskIds.add(task.getId());
            }
            if (task.getAssigneeId() != null) {
                assigneeIds.add(task.getAssigneeId());
            }
            if (task.getProjectId() != null) {
                projectIds.add(task.getProjectId());
            }
        }
        Map<UUID, int[]> standardCounts = new HashMap<>();
        try {
            standardCounts = standardCountsOf(taskIds);
        } catch (RuntimeException e) {
            log.warn("[PM任务] 标准进度聚合失败，降级为空（不影响主流程）", e);
        }
        Map<UUID, String> assigneeNames = new HashMap<>();
        try {
            assigneeNames = assigneeNamesOf(assigneeIds);
        } catch (RuntimeException e) {
            log.warn("[PM任务] 执行人显示名聚合失败，降级为空（不影响主流程）", e);
        }
        // 状态字典按项目分别取生效列表（项目级覆盖），跨项目列表也保持各项目自己的展示名/颜色
        Map<UUID, Map<String, PmTaskStateVO>> stateMaps = new HashMap<>();
        for (UUID projectId : projectIds) {
            Map<String, PmTaskStateVO> byCode = new HashMap<>();
            try {
                List<PmTaskStateVO> states = pmTaskStateBizService.effectiveStates(projectId);
                if (states != null) {
                    for (PmTaskStateVO state : states) {
                        if (state != null && state.code() != null) {
                            byCode.put(state.code(), state);
                        }
                    }
                }
            } catch (RuntimeException e) {
                log.warn("[PM任务] 状态字典读取失败，展示字段降级为空（不影响主流程）: projectId={}", projectId, e);
            }
            stateMaps.put(projectId, byCode);
        }
        for (PmTask task : rows) {
            if (task == null) {
                continue;
            }
            int[] counts = task.getId() == null ? null : standardCounts.get(task.getId());
            PmTaskStateVO state = stateMaps.getOrDefault(task.getProjectId(), Map.of()).get(task.getStatus());
            result.add(PmTaskViewAssembler.toTaskVo(task, keys.get(task.getProjectId()),
                    counts == null ? 0 : counts[0], counts == null ? 0 : counts[1],
                    task.getAssigneeId() == null ? null : assigneeNames.get(task.getAssigneeId()),
                    state == null ? null : state.name(),
                    state == null ? null : state.color(),
                    state == null ? null : state.category()));
        }
        return result;
    }

    /** 批量统计验收标准进度：taskId → [总数, 通过数]。 */
    private Map<UUID, int[]> standardCountsOf(Set<UUID> taskIds) {
        Map<UUID, int[]> counts = new HashMap<>();
        if (taskIds.isEmpty()) {
            return counts;
        }
        List<PmTaskStandard> standards = pmTaskStandardMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_TASK_STANDARD.TASK_ID, PM_TASK_STANDARD.STATUS)
                .where(PM_TASK_STANDARD.TASK_ID.in(taskIds)));
        if (standards != null) {
            for (PmTaskStandard standard : standards) {
                if (standard == null || standard.getTaskId() == null) {
                    continue;
                }
                int[] pair = counts.computeIfAbsent(standard.getTaskId(), key -> new int[2]);
                pair[0]++;
                if (PmStatus.PASSED.equals(standard.getStatus())) {
                    pair[1]++;
                }
            }
        }
        return counts;
    }

    /** 批量取账户显示名（昵称优先，空则真实姓名、登录名）。 */
    private Map<UUID, String> assigneeNamesOf(Set<UUID> accountIds) {
        Map<UUID, String> names = new HashMap<>();
        if (accountIds.isEmpty()) {
            return names;
        }
        String idIn = accountIds.stream()
                .map(id -> "UNHEX(REPLACE('" + id + "','-',''))")
                .collect(Collectors.joining(", "));
        List<SysAccount> accounts = SystemContext.callAsInternal(() -> sysAccountMapper.selectListByQuery(
                QueryWrapper.create()
                        .select(SYS_ACCOUNT.ID, SYS_ACCOUNT.NICKNAME, SYS_ACCOUNT.REAL_NAME, SYS_ACCOUNT.LOGIN_NAME)
                        .where("id IN (" + idIn + ")")));
        if (accounts != null) {
            for (SysAccount account : accounts) {
                if (account == null || account.getId() == null) {
                    continue;
                }
                String displayName = firstNonBlank(account.getNickname(), account.getRealName(),
                        account.getLoginName());
                if (displayName != null) {
                    names.put(account.getId(), displayName);
                }
            }
        }
        return names;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    /** 批量取任务所属项目 KEY（一次 IN 查询，避免 N+1）。 */
    private Map<UUID, String> projectKeysOf(List<PmTask> rows) {
        Map<UUID, String> result = new HashMap<>();
        Set<UUID> projectIds = new LinkedHashSet<>();
        if (rows != null) {
            for (PmTask task : rows) {
                if (task != null && task.getProjectId() != null) {
                    projectIds.add(task.getProjectId());
                }
            }
        }
        if (projectIds.isEmpty()) {
            return result;
        }
        List<PmProject> projects = pmProjectMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT.ID.in(projectIds)));
        if (projects != null) {
            for (PmProject project : projects) {
                if (project != null && project.getId() != null) {
                    result.put(project.getId(), project.getKey());
                }
            }
        }
        return result;
    }

    private String projectKeyOf(UUID projectId) {
        PmProject project = projectId == null ? null
                : pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        return project == null ? null : project.getKey();
    }

    private static void addChange(List<PmTaskActivityLog.FieldChange> changes, String field, String from, String to) {
        if (!Objects.equals(from, to)) {
            changes.add(new PmTaskActivityLog.FieldChange(field, from, to));
        }
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
