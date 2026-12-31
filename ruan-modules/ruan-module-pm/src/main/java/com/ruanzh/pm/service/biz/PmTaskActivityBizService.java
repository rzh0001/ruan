package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.dto.PmTaskActivityQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.vo.PmTaskActivityVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.util.PageUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmTaskActivityTableDef.PM_TASK_ACTIVITY;
import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;

/**
 * 任务活动/评论业务服务（{@code pm_task_activity}，PM 技术设计 §4.6 / §4.7 / §6.6）。
 *
 * <ul>
     *     <li>{@code GET /api/pm/task/{id}/activities}：完整活动历史分页（项目成员可见任务；
     *         API Key 请求另须 {@code pm:task:read}）；</li>
 *     <li>{@code POST /api/pm/task/{id}/comments}：评论（项目域 {@code pm:task:comment}；{@code note} 或
 *         {@code attachmentIds} 至少一项非空；生成 {@code operation=comment} 活动；每个附件 fileId 写
 *         {@code pm_task_attachment} {@code owner_type=activity, owner_id=活动id}；取消 {@code extra}）。</li>
 * </ul>
 *
 * <p>活动只追加（INSERT），不提供修改/删除；活动写入统一走 {@link PmTaskActivityLog}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmTaskActivityBizService {

    private final PmTaskActivityMapper pmTaskActivityMapper;
    private final PmTaskMapper pmTaskMapper;
    private final PmTaskAttachmentBizService pmTaskAttachmentBizService;
    private final PmTaskActivityLog pmTaskActivityLog;
    private final PmAccountNameResolver accountNameResolver;
    private final ProjectPermissionService projectPermissionService;
    private final PmTaskNotificationPublisher pmTaskNotificationPublisher;

    /**
     * 完整活动历史分页（按 created 倒序；项目成员 / superAdmin / {@code pm:project:manage} 可见任务）。
     *
     * @param taskId   任务 ID
     * @param queryDto 分页参数（可空，默认 1/10，上限 100）
     * @return 活动分页
     */
    public Page<PmTaskActivityVO> pageActivities(UUID taskId, PmTaskActivityQueryDto queryDto) {
        projectPermissionService.requireCurrentAccountId();
        PmTask task = requireTask(taskId);
        projectPermissionService.requireApiKeyProjectRead(task.getProjectId(), PmPermissionCodes.TASK_READ);
        projectPermissionService.requireVisibleProject(task.getProjectId());
        PmTaskActivityQueryDto query = queryDto != null ? queryDto : new PmTaskActivityQueryDto(null, null);
        Page<PmTaskActivity> page = PageUtils.of(query.pageNum(), query.pageSize());
        Page<PmTaskActivity> result = pmTaskActivityMapper.paginate(page, QueryWrapper.create()
                .where(PM_TASK_ACTIVITY.TASK_ID.eq(taskId))
                .orderBy(PM_TASK_ACTIVITY.CREATED.desc(), PM_TASK_ACTIVITY.ID.desc()));
        List<PmTaskActivity> rows = result == null ? List.of() : result.getRecords();
        Set<UUID> actorIds = new LinkedHashSet<>();
        if (rows != null) {
            for (PmTaskActivity activity : rows) {
                if (activity != null) {
                    actorIds.add(activity.getActorId());
                }
            }
        }
        Map<UUID, String> actorNames = accountNameResolver.namesOf(actorIds);
        List<PmTaskActivityVO> records = new ArrayList<>();
        if (rows != null) {
            for (PmTaskActivity activity : rows) {
                if (activity != null) {
                    records.add(PmTaskActivityLog.toVo(activity, actorNames.get(activity.getActorId())));
                }
            }
        }
        Page<PmTaskActivityVO> voPage = new Page<>(result == null ? PageUtils.DEFAULT_PAGE_NUM : result.getPageNumber(),
                result == null ? PageUtils.DEFAULT_PAGE_SIZE : result.getPageSize(),
                result == null ? 0L : result.getTotalRow());
        voPage.setRecords(records);
        return voPage;
    }

    /**
     * 评论（{@code POST /api/pm/task/{id}/comments}，项目域 {@code pm:task:comment}）：
     * {@code note}/{@code attachmentIds} 至少一项非空 → 写 {@code operation=comment} 活动 →
     * 把 attachmentIds（sys_file.id）挂到该活动（{@code owner_type=activity}，重复挂载幂等）。
     *
     * @param taskId 任务 ID
     * @param dto    评论参数
     * @return 新建的活动 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskActivityVO comment(UUID taskId, PmTaskCommentCreateDto dto) {
        PmTask task = requireTask(taskId);
        projectPermissionService.require(task.getProjectId(), PmPermissionCodes.TASK_COMMENT);
        String note = dto.note() == null || dto.note().isBlank() ? null : dto.note();
        List<UUID> attachmentIds = dto.attachmentIds() == null ? List.of() : dto.attachmentIds();
        if (note == null && attachmentIds.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评论内容与附件至少填写一项");
        }
        PmTaskActivity activity = pmTaskActivityLog.append(taskId, task.getProjectId(), PmStatus.OP_COMMENT,
                note, null, dto.sessionId(), dto.model());
        if (!attachmentIds.isEmpty()) {
            pmTaskAttachmentBizService.linkFiles(task.getProjectId(), PmStatus.OWNER_ACTIVITY, activity.getId(),
                    attachmentIds);
        }
        if (activity != null) {
            pmTaskNotificationPublisher.publishCommented(task, activity.getActorId(), activity.getId());
        }
        return PmTaskActivityLog.toVo(activity,
                activity == null ? null : accountNameResolver.nameOf(activity.getActorId()));
    }

    // ======================= 内部辅助 =======================

    /** 按 ID 加载任务（受项目维度数据权限过滤；不可见/已删 → 404）。 */
    private PmTask requireTask(UUID taskId) {
        PmTask task = taskId == null ? null : pmTaskMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_TASK.ID.eq(taskId)));
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "任务不存在");
        }
        return task;
    }
}
