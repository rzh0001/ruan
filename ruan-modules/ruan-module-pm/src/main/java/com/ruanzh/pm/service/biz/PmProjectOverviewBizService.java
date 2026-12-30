package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmBadCaseMapper;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.vo.PmProjectOverviewVO;
import com.ruanzh.pm.entity.vo.PmTaskStateVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmBadCaseTableDef.PM_BAD_CASE;
import static com.ruanzh.pm.entity.table.PmTaskActivityTableDef.PM_TASK_ACTIVITY;
import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;

/**
 * 项目概览统计服务（{@code GET /api/pm/project/{projectId}/overview}）。
 *
 * <p>状态字典为项目级动态配置：状态展示名/颜色/语义分类一律从项目生效状态列表读取，不硬编码状态名单；
 * 统计口径见 {@link PmProjectOverviewVO}。趋势来源 {@code pm_task_activity} 中状态变更的 edit 活动
 * （metadata 为 {@code [{field,from,to}]}），按目标状态 {@code category=done} 的日期计数，不新增表字段。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmProjectOverviewBizService {

    /** 完成趋势统计天数（含今天）。 */
    private static final int TREND_DAYS = 7;

    /** 趋势日期输出格式。 */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 独立的 metadata JSON 解析器（与全局 ObjectMapper 配置解耦）。 */
    private static final JsonMapper METADATA_MAPPER = JsonMapper.builder().build();

    private final ProjectPermissionService projectPermissionService;
    private final PmTaskStateBizService pmTaskStateBizService;
    private final PmTaskMapper pmTaskMapper;
    private final PmBadCaseMapper pmBadCaseMapper;
    private final PmTaskActivityMapper pmTaskActivityMapper;

    /**
     * 项目概览统计（任务状态计数、待验收数、Bad Case 数、近 7 天完成趋势）。
     *
     * @param projectId 项目 ID（须为当前账户可见项目；API Key 另须 {@code pm:project:read}）
     * @return 概览统计
     */
    public PmProjectOverviewVO overview(UUID projectId) {
        projectPermissionService.requireApiKeyProjectRead(projectId, PmPermissionCodes.PROJECT_READ);
        // effectiveStates 内含 requireVisibleProject 校验，并返回项目生效状态字典（全局模板 + 项目覆盖）
        List<PmTaskStateVO> states = pmTaskStateBizService.effectiveStates(projectId);
        List<PmTaskStateVO> effectiveStates = states == null ? List.of() : states;

        Map<String, Integer> countByStatus = new HashMap<>();
        int taskTotal = 0;
        List<PmTask> tasks = pmTaskMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_TASK.ID, PM_TASK.STATUS)
                .where(PM_TASK.PROJECT_ID.eq(projectId)));
        if (tasks != null) {
            for (PmTask task : tasks) {
                if (task == null) {
                    continue;
                }
                taskTotal++;
                String status = task.getStatus();
                if (status != null) {
                    countByStatus.merge(status, 1, Integer::sum);
                }
            }
        }

        Map<String, String> categoryByCode = new HashMap<>();
        int inProgress = 0;
        int done = 0;
        for (PmTaskStateVO state : effectiveStates) {
            if (state == null || state.code() == null) {
                continue;
            }
            categoryByCode.put(state.code(), state.category());
            int count = countByStatus.getOrDefault(state.code(), 0);
            if (PmStatus.CATEGORY_ACTIVE.equals(state.category())) {
                inProgress += count;
            } else if (PmStatus.CATEGORY_DONE.equals(state.category())) {
                done += count;
            }
        }
        int pendingVerify = countByStatus.getOrDefault(PmStatus.VERIFYING, 0);

        List<PmProjectOverviewVO.StatusCount> statusCounts = new ArrayList<>();
        for (PmTaskStateVO state : effectiveStates) {
            if (state == null || state.code() == null) {
                continue;
            }
            statusCounts.add(new PmProjectOverviewVO.StatusCount(state.code(), state.name(), state.color(),
                    state.category(), countByStatus.getOrDefault(state.code(), 0)));
        }
        // 字典外历史状态（如项目覆盖删除后遗留的 code）追加展示，避免计数丢失
        for (Map.Entry<String, Integer> entry : countByStatus.entrySet()) {
            if (!categoryByCode.containsKey(entry.getKey())) {
                statusCounts.add(new PmProjectOverviewVO.StatusCount(entry.getKey(), entry.getKey(), null, null,
                        entry.getValue()));
            }
        }

        long openBadCases = 0L;
        Long badCaseCount = pmBadCaseMapper.selectCountByQuery(QueryWrapper.create()
                .where(PM_BAD_CASE.PROJECT_ID.eq(projectId))
                .and(PM_BAD_CASE.STATUS.eq(PmStatus.BADCASE_STATUS_OPEN)));
        if (badCaseCount != null) {
            openBadCases = badCaseCount;
        }

        return new PmProjectOverviewVO(projectId, taskTotal, inProgress, pendingVerify, done,
                (int) openBadCases, statusCounts, completedTrend(projectId, categoryByCode));
    }

    /**
     * 近 7 天完成趋势：状态变更 edit 活动目标状态 category=done 的按日计数。
     *
     * @param projectId      项目 ID
     * @param categoryByCode 状态 code → 语义分类（项目生效状态字典）
     * @return 含今天在内连续 7 天，按日升序
     */
    private List<PmProjectOverviewVO.TrendPoint> completedTrend(UUID projectId, Map<String, String> categoryByCode) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(TREND_DAYS - 1L);
        Map<LocalDate, Integer> countByDate = new LinkedHashMap<>();
        for (LocalDate date = startDate; !date.isAfter(today); date = date.plusDays(1)) {
            countByDate.put(date, 0);
        }
        // metadata 为 MySQL json 列：存储后会规范化（冒号/逗号后插入空格且键顺序不保证），
        // 不能用 LIKE '"field":"status"' 精确匹配，改为取近 7 天 edit 活动后在 Java 侧解析过滤
        List<PmTaskActivity> activities = pmTaskActivityMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_TASK_ACTIVITY.ID, PM_TASK_ACTIVITY.METADATA, PM_TASK_ACTIVITY.CREATED)
                .where(PM_TASK_ACTIVITY.PROJECT_ID.eq(projectId))
                .and(PM_TASK_ACTIVITY.OPERATION.eq(PmStatus.OP_EDIT))
                .and(PM_TASK_ACTIVITY.CREATED.ge(startDate.atStartOfDay())));
        if (activities != null) {
            for (PmTaskActivity activity : activities) {
                if (activity == null || activity.getMetadata() == null || activity.getCreated() == null) {
                    continue;
                }
                String toStatus = statusChangeTarget(activity.getMetadata());
                if (toStatus == null || !PmStatus.CATEGORY_DONE.equals(categoryByCode.get(toStatus))) {
                    continue;
                }
                LocalDate date = activity.getCreated().toLocalDate();
                if (countByDate.containsKey(date)) {
                    countByDate.merge(date, 1, Integer::sum);
                }
            }
        }
        List<PmProjectOverviewVO.TrendPoint> trend = new ArrayList<>(countByDate.size());
        for (Map.Entry<LocalDate, Integer> entry : countByDate.entrySet()) {
            trend.add(new PmProjectOverviewVO.TrendPoint(entry.getKey().format(DATE_FORMATTER), entry.getValue()));
        }
        return trend;
    }

    /**
     * 从 edit 活动 metadata（{@code [{field,from,to}]}）解析状态变更的目标状态 code。
     *
     * @param metadata 活动 metadata JSON
     * @return 目标状态 code；非状态变更或解析失败返回 null
     */
    @SuppressWarnings("unchecked")
    private static String statusChangeTarget(String metadata) {
        try {
            List<Map<String, Object>> changes = METADATA_MAPPER.readValue(metadata, List.class);
            if (changes == null) {
                return null;
            }
            for (Map<String, Object> change : changes) {
                if (change == null) {
                    continue;
                }
                if ("status".equals(change.get("field")) && change.get("to") != null) {
                    return String.valueOf(change.get("to"));
                }
            }
        } catch (RuntimeException e) {
            log.debug("[PM概览] 活动 metadata 解析失败，忽略该条: {}", metadata, e);
        }
        return null;
    }
}
