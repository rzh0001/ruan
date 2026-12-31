package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmBadCaseMapper;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.entity.PmBadCase;
import com.ruanzh.pm.entity.PmPlan;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.vo.PmBadCaseVO;
import com.ruanzh.pm.entity.vo.PmPlanVO;
import com.ruanzh.pm.entity.vo.PmProjectBriefVO;
import com.ruanzh.pm.entity.vo.PmTaskActivityVO;
import com.ruanzh.pm.entity.vo.PmTaskAttachmentVO;
import com.ruanzh.pm.entity.vo.PmTaskContextVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.entity.vo.PmTaskStandardVO;
import com.ruanzh.pm.entity.vo.PmTaskVO;
import com.ruanzh.pm.util.PmTaskNoAllocator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmBadCaseTableDef.PM_BAD_CASE;
import static com.ruanzh.pm.entity.table.PmPlanTableDef.PM_PLAN;
import static com.ruanzh.pm.entity.table.PmTaskActivityTableDef.PM_TASK_ACTIVITY;

/**
 * 任务视图装配器（PM 技术设计 §4.5：详情 {@code GET /api/pm/task/{id}} 与 Agent 上下文
 * {@code GET /api/pm/task/{id}/context} <b>复用同一装配器</b>，避免字段漂移）。
 *
 * <p>公共部分（{@code task} + {@code standards}（含 {@code cases}）+ {@code project} 基础信息 +
 * {@code plan}）由 {@link #assembleDetail} 装配；上下文在其上追加 {@code activities}（最近 50 条，含
 * sessionId/model）、{@code attachments}（含 attachmentId/fileId/downloadUrl——受控下载地址）、
 * {@code badCases}（本任务）与 {@code checklistBadCases}（同项目 {@code status=checklist} 经验库带入）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PmTaskViewAssembler {

    private final PmTaskStandardBizService pmTaskStandardBizService;
    private final PmTaskAttachmentBizService pmTaskAttachmentBizService;
    private final PmPlanMapper pmPlanMapper;
    private final PmTaskActivityMapper pmTaskActivityMapper;
    private final PmBadCaseMapper pmBadCaseMapper;
    private final PmAccountNameResolver accountNameResolver;

    /**
     * 装配任务本体视图（轻量；详情端点）。
     *
     * @param task    任务实体
     * @param project 所属项目实体（提供 key/名称/代码定位指针）
     * @return 任务本体视图
     */
    public PmTaskDetailVO assembleDetail(PmTask task, PmProject project) {
        if (task == null) {
            return null;
        }
        String projectKey = project == null ? null : project.getKey();
        List<PmTaskStandardVO> standards = pmTaskStandardBizService.listByTask(task.getId());
        PmPlanVO plan = null;
        if (task.getPlanId() != null) {
            PmPlan dbPlan = pmPlanMapper.selectOneByQuery(QueryWrapper.create()
                    .where(PM_PLAN.ID.eq(task.getPlanId())));
            plan = PmPlanBizService.toVo(dbPlan);
        }
        Map<UUID, String> names = accountNameResolver.namesOf(
                Arrays.asList(task.getAssigneeId(), task.getReporterId()));
        String assigneeName = task.getAssigneeId() == null ? null : names.get(task.getAssigneeId());
        String reporterName = task.getReporterId() == null ? null : names.get(task.getReporterId());
        return new PmTaskDetailVO(toTaskVo(task, projectKey, null, null,
                assigneeName, reporterName, null, null, null),
                standards, toProjectBrief(project), plan);
    }

    /**
     * 装配 Agent 一次性上下文包（= 任务本体视图 + 最近 50 条活动 + 附件 + badCases + checklistBadCases）。
     *
     * @param task    任务实体
     * @param project 所属项目实体
     * @return 任务上下文包
     */
    public PmTaskContextVO assembleContext(PmTask task, PmProject project) {
        if (task == null) {
            return null;
        }
        PmTaskDetailVO detail = assembleDetail(task, project);
        List<UUID> standardIds = new ArrayList<>();
        if (detail.standards() != null) {
            for (PmTaskStandardVO standard : detail.standards()) {
                if (standard != null && standard.id() != null) {
                    standardIds.add(standard.id());
                }
            }
        }
        // 最近 50 条活动（含 sessionId/model）
        List<PmTaskActivity> latestActivities = pmTaskActivityMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_ACTIVITY.TASK_ID.eq(task.getId()))
                .orderBy(PM_TASK_ACTIVITY.CREATED.desc(), PM_TASK_ACTIVITY.ID.desc())
                .limit(PmStatus.CONTEXT_ACTIVITY_LIMIT));
        Set<UUID> actorIds = new LinkedHashSet<>();
        if (latestActivities != null) {
            for (PmTaskActivity activity : latestActivities) {
                if (activity != null) {
                    actorIds.add(activity.getActorId());
                }
            }
        }
        Map<UUID, String> actorNames = accountNameResolver.namesOf(actorIds);
        List<PmTaskActivityVO> activities = new ArrayList<>();
        if (latestActivities != null) {
            for (PmTaskActivity activity : latestActivities) {
                if (activity != null) {
                    activities.add(PmTaskActivityLog.toVo(activity, actorNames.get(activity.getActorId())));
                }
            }
        }
        // 任务相关附件：任务本体 + 验收标准 + 该任务的全部活动（含评论附件）
        List<UUID> activityIds = listActivityIds(task.getId());
        List<PmTaskAttachmentVO> attachments = pmTaskAttachmentBizService.listByTask(task, standardIds, activityIds);
        // 本任务的 Bad Case
        List<PmBadCaseVO> badCases = toBadCaseVos(pmBadCaseMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_BAD_CASE.TASK_ID.eq(task.getId()))
                .orderBy(PM_BAD_CASE.CREATED.desc(), PM_BAD_CASE.ID.desc())));
        // 同项目已沉淀检查项（status=checklist 经验库带入）
        List<PmBadCaseVO> checklistBadCases = toBadCaseVos(pmBadCaseMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_BAD_CASE.PROJECT_ID.eq(task.getProjectId()))
                .and(PM_BAD_CASE.STATUS.eq(PmStatus.BADCASE_STATUS_CHECKLIST))
                .orderBy(PM_BAD_CASE.CREATED.desc(), PM_BAD_CASE.ID.desc())));
        return new PmTaskContextVO(detail.task(), detail.standards(), detail.project(), detail.plan(),
                activities, attachments, badCases, checklistBadCases);
    }

    // ======================= 内部辅助 =======================

    /** 该任务全部活动 ID（附件归属 activity 的 owner_id 集合，用于收齐评论附件）。 */
    private List<UUID> listActivityIds(UUID taskId) {
        List<UUID> ids = new ArrayList<>();
        List<PmTaskActivity> rows = pmTaskActivityMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_TASK_ACTIVITY.ID)
                .where(PM_TASK_ACTIVITY.TASK_ID.eq(taskId)));
        if (rows != null) {
            for (PmTaskActivity row : rows) {
                if (row != null && row.getId() != null) {
                    ids.add(row.getId());
                }
            }
        }
        return ids;
    }

    private static List<PmBadCaseVO> toBadCaseVos(List<PmBadCase> rows) {
        List<PmBadCaseVO> result = new ArrayList<>();
        if (rows != null) {
            for (PmBadCase row : rows) {
                if (row != null) {
                    result.add(PmBadCaseBizService.toVo(row));
                }
            }
        }
        return result;
    }

    private static PmProjectBriefVO toProjectBrief(PmProject project) {
        if (project == null) {
            return null;
        }
        return new PmProjectBriefVO(project.getId(), project.getKey(), project.getName(),
                project.getRepoUrl());
    }

    /**
     * 任务实体 → VO（带 {@code key = project.key + "-" + num}，响应不暴露 deleted/delete_time）。
     *
     * <p>基础映射，聚合字段（标准进度、执行人/报告人显示名、状态展示字段）留空；列表与写接口由
     * {@code PmTaskBizService} 批量聚合后走 9 参重载填充。</p>
     *
     * @param entity     任务实体
     * @param projectKey 项目 KEY（可空）
     * @return 任务 VO
     */
    public static PmTaskVO toTaskVo(PmTask entity, String projectKey) {
        return toTaskVo(entity, projectKey, null, null, null, null, null, null, null);
    }

    /**
     * 任务实体 → VO（带聚合展示字段：标准进度、执行人/报告人显示名、状态名称/颜色/分类）。
     *
     * @param entity          任务实体
     * @param projectKey      项目 KEY（可空）
     * @param standardsTotal  验收标准总数
     * @param standardsPassed 验收标准已通过数
     * @param assigneeName    执行人显示名
     * @param reporterName    报告人显示名
     * @param statusName      状态显示名
     * @param statusColor     状态显示色
     * @param statusCategory  状态语义分类
     * @return 任务 VO
     */
    public static PmTaskVO toTaskVo(PmTask entity, String projectKey, Integer standardsTotal,
                                    Integer standardsPassed, String assigneeName, String reporterName,
                                    String statusName, String statusColor, String statusCategory) {
        if (entity == null) {
            return null;
        }
        String key = projectKey != null && entity.getNum() != null
                ? PmTaskNoAllocator.taskKey(projectKey, entity.getNum()) : null;
        return new PmTaskVO(entity.getId(), entity.getProjectId(), entity.getNum(), key, entity.getType(),
                entity.getTitle(), entity.getDescription(), entity.getStatus(), entity.getPriority(),
                entity.getAssigneeId(), entity.getReporterId(), entity.getParentId(), entity.getPlanId(),
                entity.getEstimate(), entity.getCreated(), entity.getCreatedBy(), entity.getUpdated(),
                entity.getUpdatedBy(), entity.getVersion(), standardsTotal, standardsPassed, assigneeName,
                reporterName, statusName, statusColor, statusCategory);
    }
}
