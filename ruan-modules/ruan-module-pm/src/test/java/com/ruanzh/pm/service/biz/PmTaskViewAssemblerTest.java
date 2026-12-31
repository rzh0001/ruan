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
import com.ruanzh.pm.entity.vo.PmTaskAttachmentVO;
import com.ruanzh.pm.entity.vo.PmTaskContextVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.entity.vo.PmTaskStandardVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskViewAssembler} 单测：详情与 context 复用同一装配器的一致性——
 * 公共部分（task 带 key/stds含 cases/project brief/plan）完全一致；context 额外带最近 50 条活动、
 * 附件（受控 downloadUrl）、badCases、checklistBadCases。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskViewAssemblerTest {

    @Mock
    private PmTaskStandardBizService pmTaskStandardBizService;
    @Mock
    private PmTaskAttachmentBizService pmTaskAttachmentBizService;
    @Mock
    private PmPlanMapper pmPlanMapper;
    @Mock
    private PmTaskActivityMapper pmTaskActivityMapper;
    @Mock
    private PmBadCaseMapper pmBadCaseMapper;
    @Mock
    private PmAccountNameResolver accountNameResolver;

    @InjectMocks
    private PmTaskViewAssembler assembler;

    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID planId = UUID.randomUUID();

    private PmTask task() {
        PmTask t = new PmTask();
        t.setId(taskId);
        t.setProjectId(projectId);
        t.setNum(12);
        t.setType(PmStatus.TYPE_TASK);
        t.setTitle("任务");
        t.setStatus(PmStatus.BACKLOG);
        t.setPriority(3);
        t.setPlanId(planId);
        t.setVersion(0L);
        return t;
    }

    private PmProject project() {
        PmProject p = new PmProject();
        p.setId(projectId);
        p.setKey("PROJ");
        p.setName("项目");
        p.setRepoUrl("https://git.example.com/r");
        return p;
    }

    @Test
    void assembleDetail_containsTaskStandardsProjectBriefAndPlan() {
        PmTaskStandardVO standard = new PmTaskStandardVO(UUID.randomUUID(), projectId, taskId, "std",
                PmStatus.PENDING, List.of(), null, null, null, null, 0L);
        when(pmTaskStandardBizService.listByTask(taskId)).thenReturn(List.of(standard));
        PmPlan plan = new PmPlan();
        plan.setId(planId);
        plan.setProjectId(projectId);
        plan.setName("计划");
        plan.setStatus(PmStatus.PLAN_PLANNED);
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan);

        PmTaskDetailVO detail = assembler.assembleDetail(task(), project());

        assertNotNull(detail);
        assertEquals("PROJ-12", detail.task().key(), "task.key = project.key + '-' + num");
        assertEquals(taskId, detail.task().id());
        assertEquals(1, detail.standards().size());
        assertEquals("PROJ", detail.project().key());
        assertEquals("https://git.example.com/r", detail.project().repoUrl());
        assertEquals("计划", detail.plan().name());
        assertEquals(0L, detail.task().version());
    }

    @Test
    void assembleDetail_fillsAssigneeAndReporterNames() {
        UUID assigneeId = UUID.randomUUID();
        UUID reporterId = UUID.randomUUID();
        PmTask withPeople = task();
        withPeople.setAssigneeId(assigneeId);
        withPeople.setReporterId(reporterId);
        when(accountNameResolver.namesOf(any()))
                .thenReturn(Map.of(assigneeId, "总助", reporterId, "老八"));

        PmTaskDetailVO detail = assembler.assembleDetail(withPeople, project());

        assertEquals("总助", detail.task().assigneeName());
        assertEquals("老八", detail.task().reporterName());
    }

    @Test
    void assembleContext_sharesDetailAssembly_andAppendsActivitiesAttachmentsBadCases() {
        PmTaskActivity activity = new PmTaskActivity();
        activity.setId(UUID.randomUUID());
        activity.setProjectId(projectId);
        activity.setTaskId(taskId);
        activity.setOperation(PmStatus.OP_COMMENT);
        activity.setActorId(UUID.randomUUID());
        activity.setActorType(PmStatus.ACTOR_USER);
        activity.setSessionId("sess");
        activity.setModel("model");
        activity.setCreated(LocalDateTime.now());
        when(pmTaskActivityMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(activity), List.of(activity));
        PmTaskStandardVO standard = new PmTaskStandardVO(UUID.randomUUID(), projectId, taskId, "std",
                PmStatus.PENDING, List.of(), null, null, null, null, 0L);
        when(pmTaskStandardBizService.listByTask(taskId)).thenReturn(List.of(standard));
        when(pmTaskAttachmentBizService.listByTask(any(), anyList(), anyList()))
                .thenReturn(List.of(new PmTaskAttachmentVO(UUID.randomUUID(), projectId, UUID.randomUUID(),
                        PmStatus.OWNER_ACTIVITY, activity.getId(), "a.png", "image/png", 1L,
                        "/api/pm/attachment/x/download", null, null, null, null, 0L)));
        PmBadCase badCase = new PmBadCase();
        badCase.setId(UUID.randomUUID());
        badCase.setProjectId(projectId);
        badCase.setTaskId(taskId);
        badCase.setStatus(PmStatus.BADCASE_STATUS_OPEN);
        PmBadCase checklist = new PmBadCase();
        checklist.setId(UUID.randomUUID());
        checklist.setProjectId(projectId);
        checklist.setTaskId(UUID.randomUUID());
        checklist.setStatus(PmStatus.BADCASE_STATUS_CHECKLIST);
        when(pmBadCaseMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(badCase), List.of(checklist));

        PmTaskDetailVO detail = assembler.assembleDetail(task(), project());
        PmTaskContextVO context = assembler.assembleContext(task(), project());

        // 公共部分一致（同一装配器）
        assertEquals(detail.task(), context.task());
        assertEquals(detail.standards(), context.standards());
        assertEquals(detail.project(), context.project());
        assertEquals(detail.plan(), context.plan());
        // context 追加
        assertEquals(1, context.activities().size());
        assertEquals("sess", context.activities().get(0).sessionId());
        assertEquals("model", context.activities().get(0).model());
        assertEquals(1, context.attachments().size());
        assertTrue(context.attachments().get(0).downloadUrl().contains("/api/pm/attachment/"));
        assertEquals(1, context.badCases().size());
        assertEquals(taskId, context.badCases().get(0).taskId());
        assertEquals(1, context.checklistBadCases().size());
        assertEquals(PmStatus.BADCASE_STATUS_CHECKLIST, context.checklistBadCases().get(0).status());

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskActivityMapper, times(2)).selectListByQuery(captor.capture());
        String latestSql = captor.getAllValues().get(0).toSQL();
        assertTrue(latestSql.contains("`task_id` =") && latestSql.contains("`created` DESC")
                && latestSql.contains("LIMIT 50"), "最近 50 条活动按 created 倒序: " + latestSql);
        ArgumentCaptor<QueryWrapper> badCaseCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmBadCaseMapper, times(2)).selectListByQuery(badCaseCaptor.capture());
        assertTrue(badCaseCaptor.getAllValues().get(1).toSQL().contains("`status` ="),
                "checklistBadCases 按 status=checklist 过滤");
    }

    @Test
    void toTaskVo_nullSafe_andNoPlanWhenPlanIdNull() {
        assertNull(PmTaskViewAssembler.toTaskVo(null, "PROJ"));
        PmTask noPlan = task();
        noPlan.setPlanId(null);
        when(pmTaskStandardBizService.listByTask(taskId)).thenReturn(List.of());
        PmTaskDetailVO detail = assembler.assembleDetail(noPlan, project());
        assertNull(detail.plan());
        assertNull(PmTaskViewAssembler.toTaskVo(noPlan, null).key());
    }
}
