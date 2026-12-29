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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmProjectOverviewBizService} 单测（Mockito，不连 DB）：
 * 状态字典项目级动态读取（展示名/颜色/分类不硬编码）、状态计数汇总（进行中/待验收/已完成）、
 * Bad Case 待处理计数、近 7 天完成趋势（edit 活动 status→done 按日计数）、字典外历史状态追加、
 * 权限校验委托（API Key 须 pm:project:read）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmProjectOverviewBizServiceTest {

    @Mock
    private ProjectPermissionService projectPermissionService;
    @Mock
    private PmTaskStateBizService pmTaskStateBizService;
    @Mock
    private PmTaskMapper pmTaskMapper;
    @Mock
    private PmBadCaseMapper pmBadCaseMapper;
    @Mock
    private PmTaskActivityMapper pmTaskActivityMapper;

    private PmProjectOverviewBizService service;

    private final UUID projectId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmProjectOverviewBizService(projectPermissionService, pmTaskStateBizService,
                pmTaskMapper, pmBadCaseMapper, pmTaskActivityMapper);
    }

    private static PmTaskStateVO state(String code, String name, String color, String category, int sortOrder) {
        return new PmTaskStateVO(UUID.randomUUID(), null, code, name, color, category, sortOrder,
                null, null, null, null, 0L);
    }

    private static PmTask task(String status) {
        PmTask task = new PmTask();
        task.setId(UUID.randomUUID());
        task.setProjectId(UUID.randomUUID());
        task.setStatus(status);
        return task;
    }

    private static PmTaskActivity statusActivity(String metadata, LocalDateTime created) {
        PmTaskActivity activity = new PmTaskActivity();
        activity.setId(UUID.randomUUID());
        activity.setOperation(PmStatus.OP_EDIT);
        activity.setMetadata(metadata);
        activity.setCreated(created);
        return activity;
    }

    @Test
    void overview_aggregatesStatusCounts_fromProjectStatusDictionary_andTrendFromActivities() {
        when(pmTaskStateBizService.effectiveStates(projectId)).thenReturn(List.of(
                state(PmStatus.BACKLOG, "待规划", "#8B8C8F", PmStatus.CATEGORY_TODO, 1),
                state(PmStatus.DEVELOPING, "开发中", "#3B82F6", PmStatus.CATEGORY_ACTIVE, 2),
                state(PmStatus.VERIFYING, "验收中", "#8B5CF6", PmStatus.CATEGORY_ACTIVE, 3),
                state(PmStatus.DONE, "已完成", "#22C55E", PmStatus.CATEGORY_DONE, 4),
                state(PmStatus.CLOSED, "已关闭", "#6B7280", PmStatus.CATEGORY_DONE, 5)));
        List<PmTask> tasks = new ArrayList<>();
        tasks.add(task(PmStatus.BACKLOG));
        tasks.add(task(PmStatus.BACKLOG));
        tasks.add(task(PmStatus.DEVELOPING));
        tasks.add(task(PmStatus.VERIFYING));
        tasks.add(task(PmStatus.DONE));
        tasks.add(task("legacy_custom"));
        when(pmTaskMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(tasks);
        when(pmBadCaseMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(2L);

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<PmTaskActivity> activities = new ArrayList<>();
        activities.add(statusActivity("[{\"field\":\"status\",\"from\":\"developing\",\"to\":\"done\"}]", now));
        activities.add(statusActivity("[{\"field\":\"status\",\"from\":\"developing\",\"to\":\"closed\"}]",
                today.minusDays(1).atTime(10, 0)));
        activities.add(statusActivity("[{\"field\":\"status\",\"from\":\"done\",\"to\":\"verifying\"}]", now));
        activities.add(statusActivity("[{\"field\":\"title\",\"from\":\"a\",\"to\":\"b\"}]", now));
        activities.add(statusActivity("not-json", now));
        activities.add(statusActivity(null, now));
        activities.add(statusActivity("[{\"field\":\"status\",\"from\":\"developing\",\"to\":\"done\"}]",
                today.minusDays(10).atTime(10, 0)));
        when(pmTaskActivityMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(activities);

        PmProjectOverviewVO overview = service.overview(projectId);

        verify(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.PROJECT_READ);
        assertEquals(projectId, overview.projectId());
        assertEquals(6, overview.taskTotal(), "任务总数");
        assertEquals(2, overview.inProgress(), "进行中 = category=active 汇总（developing 1 + verifying 1）");
        assertEquals(1, overview.pendingVerify(), "待验收 = code=verifying 计数");
        assertEquals(1, overview.done(), "已完成 = category=done 汇总");
        assertEquals(2, overview.badCaseOpen(), "Bad Case 待处理数");

        assertEquals(6, overview.statusCounts().size(), "生效状态全量（含 0 计数）+ 字典外历史状态追加");
        PmProjectOverviewVO.StatusCount backlog = overview.statusCounts().get(0);
        assertEquals(PmStatus.BACKLOG, backlog.code());
        assertEquals("待规划", backlog.name(), "展示名来自状态字典");
        assertEquals("#8B8C8F", backlog.color(), "颜色来自状态字典");
        assertEquals(PmStatus.CATEGORY_TODO, backlog.category(), "分类来自状态字典");
        assertEquals(2, backlog.count());
        assertEquals(0, overview.statusCounts().get(4).count(), "已关闭无任务，仍按字典顺序保留 0 计数");
        PmProjectOverviewVO.StatusCount legacy = overview.statusCounts().get(5);
        assertEquals("legacy_custom", legacy.code(), "字典外历史状态追加展示，避免计数丢失");
        assertEquals("legacy_custom", legacy.name());
        assertEquals(1, legacy.count());

        assertEquals(7, overview.completedTrend().size(), "含今天连续 7 天");
        assertEquals(today.minusDays(6).toString(), overview.completedTrend().get(0).date());
        assertEquals(today.toString(), overview.completedTrend().get(6).date());
        assertEquals(1, overview.completedTrend().get(6).count(), "今天 status→done 计 1 次（忽略非 done/非法 metadata）");
        assertEquals(1, overview.completedTrend().get(5).count(), "昨天 status→closed 计 1 次");
        assertEquals(0, overview.completedTrend().get(0).count());
    }

    @Test
    void overview_emptyStatesAndNoTasks_returnsZeroStatsWithEmptyDictionary() {
        when(pmTaskStateBizService.effectiveStates(projectId)).thenReturn(List.of());
        when(pmTaskMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        when(pmBadCaseMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        when(pmTaskActivityMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());

        PmProjectOverviewVO overview = service.overview(projectId);

        assertEquals(0, overview.taskTotal());
        assertEquals(0, overview.inProgress());
        assertEquals(0, overview.pendingVerify());
        assertEquals(0, overview.done());
        assertEquals(0, overview.badCaseOpen());
        assertTrue(overview.statusCounts().isEmpty());
        assertEquals(7, overview.completedTrend().size());
        assertTrue(overview.completedTrend().stream().allMatch(point -> point.count() == 0));
    }
}
