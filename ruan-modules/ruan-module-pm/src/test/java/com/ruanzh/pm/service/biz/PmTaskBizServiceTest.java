package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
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
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
 * {@link PmTaskBizService} 单测（Mockito，不连 DB，§4.2–§4.6 / §6.6）：
 * 任务列表/详情/上下文（装配器复用）、创建（默认 backlog、num 事务计数器、初始标准/案例、system 活动）、
 * 普通更新（pm:task:edit、version 条件更新、diff 活动）、改状态（生效状态集合校验、可自由编辑无 DoD）、
 * 逻辑删（pm:task:delete、version、活动）、评论+状态/标准（按动作判权、同一事务、任一 0 行 409、证据/附件归属）、
 * 默认 project_member 限制（assignee/创建者才可编辑；不能转派/改 parent；admin/owner 任意）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskBizServiceTest {

    @Mock
    private PmTaskService pmTaskService;
    @Mock
    private PmTaskMapper pmTaskMapper;
    @Mock
    private PmTaskStandardService pmTaskStandardService;
    @Mock
    private PmTaskCaseService pmTaskCaseService;
    @Mock
    private PmTaskStandardMapper pmTaskStandardMapper;
    @Mock
    private PmProjectMapper pmProjectMapper;
    @Mock
    private PmPlanMapper pmPlanMapper;
    @Mock
    private PmProjectMemberMapper pmProjectMemberMapper;
    @Mock
    private PmTaskNoAllocator pmTaskNoAllocator;
    @Mock
    private PmTaskStateBizService pmTaskStateBizService;
    @Mock
    private PmTaskStandardBizService pmTaskStandardBizService;
    @Mock
    private PmTaskActivityBizService pmTaskActivityBizService;
    @Mock
    private PmTaskAttachmentBizService pmTaskAttachmentBizService;
    @Mock
    private PmTaskActivityLog pmTaskActivityLog;
    @Mock
    private PmTaskViewAssembler pmTaskViewAssembler;
    @Mock
    private ProjectPermissionService projectPermissionService;
    @Mock
    private PmTaskNotificationPublisher pmTaskNotificationPublisher;
    @Mock
    private PmAccountNameResolver accountNameResolver;

    private PmTaskBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final UUID otherAccountId = UUID.randomUUID();
    private LoginAccount loginAccount;

    @BeforeEach
    void setUp() {
        service = new PmTaskBizService(pmTaskService, pmTaskMapper, pmTaskStandardService, pmTaskCaseService,
                pmTaskStandardMapper, pmProjectMapper, pmPlanMapper, pmProjectMemberMapper, pmTaskNoAllocator,
                pmTaskStateBizService, pmTaskStandardBizService, pmTaskActivityBizService,
                pmTaskAttachmentBizService, pmTaskActivityLog, pmTaskViewAssembler, projectPermissionService,
                pmTaskNotificationPublisher, accountNameResolver);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(accountId);
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(project());
        when(projectPermissionService.roleCodeOf(any(), any())).thenReturn(PmPermissionCodes.ROLE_PROJECT_ADMIN);
        loginAccount = new LoginAccount();
        loginAccount.setId(accountId);
        when(projectPermissionService.currentAccountOrNull()).thenReturn(loginAccount);
        // 默认项目角色持有编辑与验收码；仅状态推进用例按需覆盖为 verify-only / edit-only
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_EDIT, PmPermissionCodes.TASK_VERIFY));
        when(pmTaskStateBizService.effectiveStates(projectId)).thenReturn(states());
        when(pmTaskActivityLog.append(any(), any(), anyString(), any(), any(), any(), any()))
                .thenReturn(activity(PmStatus.OP_COMMENT));
        when(pmTaskActivityLog.appendSystem(any(), any(), anyString(), any()))
                .thenReturn(activity(PmStatus.OP_SYSTEM));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void bindApiKey(Set<String> allowedCodes) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                new ApiKeyIdentity(UUID.randomUUID(), "pk_status_test", accountId, loginAccount, allowedCodes));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private PmProject project() {
        return project(projectId);
    }

    private static PmProject project(UUID id) {
        PmProject p = new PmProject();
        p.setId(id);
        p.setKey("PROJ");
        p.setName("项目");
        p.setRepoUrl("https://git.example.com/repo");
        return p;
    }

    private static List<PmTaskStateVO> states() {
        return List.of(
                new PmTaskStateVO(UUID.randomUUID(), null, PmStatus.BACKLOG, "待规划", "#fff", "todo", 1,
                        null, null, null, null, 0L),
                new PmTaskStateVO(UUID.randomUUID(), null, PmStatus.TODO, "待办", "#fff", "todo", 2,
                        null, null, null, null, 0L),
                new PmTaskStateVO(UUID.randomUUID(), null, PmStatus.DONE, "已完成", "#fff", "done", 3,
                        null, null, null, null, 0L));
    }

    private PmTask task(UUID id, UUID assigneeId, UUID reporterId, String type, String status, long version) {
        PmTask t = new PmTask();
        t.setId(id);
        t.setProjectId(projectId);
        t.setNum(7);
        t.setType(type);
        t.setTitle("原任务");
        t.setDescription("原描述");
        t.setStatus(status);
        t.setPriority(3);
        t.setAssigneeId(assigneeId);
        t.setReporterId(reporterId);
        t.setVersion(version);
        return t;
    }

    private PmTaskActivity activity(String operation) {
        PmTaskActivity a = new PmTaskActivity();
        a.setId(UUID.randomUUID());
        a.setProjectId(projectId);
        a.setTaskId(taskId);
        a.setOperation(operation);
        a.setActorId(accountId);
        a.setActorType(PmStatus.ACTOR_USER);
        a.setVersion(0L);
        return a;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmTask> chainMock(boolean updated) {
        UpdateChain<PmTask> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    private static java.util.List<Object> conditionValues(UpdateChain<?> chain) {
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, org.mockito.Mockito.atLeastOnce()).and(andCaptor.capture());
        java.util.List<Object> values = new java.util.ArrayList<>();
        values.add(whereCaptor.getValue().getValue());
        andCaptor.getAllValues().forEach(c -> values.add(c.getValue()));
        return values;
    }

    // ==================== GET /api/pm/task/{id} & context ====================

    @Test
    void detail_loadsTaskAndProject_assemblesDetail() {
        PmTask task = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task);
        PmTaskDetailVO detail = new PmTaskDetailVO(null, List.of(), null, null);
        when(pmTaskViewAssembler.assembleDetail(eq(task), any(PmProject.class))).thenReturn(detail);

        PmTaskDetailVO result = service.detail(taskId);

        assertEquals(detail, result);
        verify(projectPermissionService).requireVisibleProject(projectId);
        verify(pmTaskViewAssembler).assembleDetail(eq(task), any(PmProject.class));
    }

    @Test
    void detail_taskNotFound404_orProjectNotVisible404() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.detail(taskId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException exProj = assertThrows(BusinessException.class, () -> service.detail(taskId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exProj.getCode());
    }

    @Test
    void context_reusesAssembler_withTaskAndProject() {
        PmTask task = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task);
        PmTaskContextVO ctx = new PmTaskContextVO(null, List.of(), null, null, List.of(), List.of(), List.of(), List.of());
        when(pmTaskViewAssembler.assembleContext(eq(task), any(PmProject.class))).thenReturn(ctx);

        assertEquals(ctx, service.context(taskId));
        verify(pmTaskViewAssembler).assembleContext(eq(task), any(PmProject.class));
    }

    // ==================== GET /api/pm/task ====================

    @Test
    void page_filtersAndBuildsProjectKey_onTaskVo() {
        Page<PmTask> dbPage = new Page<>(2, 20, 41);
        dbPage.setRecords(List.of(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 0L)));
        when(pmTaskService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        PmProject project = project();
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(project));

        Page<PmTaskVO> result = service.page(new PmTaskQueryDto(projectId, "todo", null, otherAccountId, null,
                null, null, "关键", null, 2, 20));

        assertEquals(2, result.getPageNumber());
        assertEquals(41, result.getTotalRow());
        assertEquals(1, result.getRecords().size());
        PmTaskVO vo = result.getRecords().get(0);
        assertEquals("PROJ-7", vo.key(), "任务 VO 带 project.key + '-' + num");
        verify(projectPermissionService).requireVisibleProject(projectId);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskService).page(any(Page.class), captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("`project_id` =") && sql.contains("`status` =") && sql.contains("`assignee_id` ="),
                "筛选项生效: " + sql);
        assertTrue(sql.contains("`title` LIKE '%关键%'") && sql.contains("`description` LIKE '%关键%'"),
                "keyword 模糊匹配 title/description: " + sql);
        assertTrue(sql.contains("`updated` DESC"), "默认 updated desc: " + sql);
    }

    @Test
    void page_titleKeyword_matchesTitleOnly() {
        Page<PmTask> dbPage = new Page<>(1, 10, 1);
        dbPage.setRecords(List.of(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 0L)));
        when(pmTaskService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(project()));

        service.page(new PmTaskQueryDto(projectId, null, null, null, null,
                null, null, null, "标题词", 1, 10));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskService).page(any(Page.class), captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("`title` LIKE '%标题词%'"), "titleKeyword 模糊匹配 title: " + sql);
        assertFalse(sql.contains("`description` LIKE"), "titleKeyword 不匹配 description: " + sql);
    }

    @Test
    void page_enrichesStandardsProgress_assigneeName_andStatusDictionaryFields() {
        Page<PmTask> dbPage = new Page<>(1, 10, 1);
        dbPage.setRecords(List.of(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 0L)));
        when(pmTaskService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(project()));
        com.ruanzh.pm.entity.PmTaskStandard passed = new com.ruanzh.pm.entity.PmTaskStandard();
        passed.setTaskId(taskId);
        passed.setStatus(PmStatus.PASSED);
        com.ruanzh.pm.entity.PmTaskStandard pending = new com.ruanzh.pm.entity.PmTaskStandard();
        pending.setTaskId(taskId);
        pending.setStatus(PmStatus.PENDING);
        when(pmTaskStandardMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(passed, pending));
        when(accountNameResolver.namesOf(any()))
                .thenReturn(Map.of(otherAccountId, "老八", accountId, "总助"));

        Page<PmTaskVO> result = service.page(new PmTaskQueryDto(projectId, null, null, null, null,
                null, null, null, null, 1, 10));

        PmTaskVO vo = result.getRecords().get(0);
        assertEquals(2, vo.standardsTotal(), "验收标准总数聚合");
        assertEquals(1, vo.standardsPassed(), "验收标准通过数聚合");
        assertEquals("老八", vo.assigneeName(), "执行人显示名昵称优先");
        assertEquals("总助", vo.reporterName(), "报告人显示名昵称优先");
        assertEquals("待办", vo.statusName(), "状态显示名来自项目生效状态字典");
        assertEquals("#fff", vo.statusColor(), "状态颜色来自项目生效状态字典");
        assertEquals(PmStatus.CATEGORY_TODO, vo.statusCategory(), "状态分类来自项目生效状态字典");
    }

    @Test
    void page_enrichmentFailure_degradesWithoutFailingList() {
        Page<PmTask> dbPage = new Page<>(1, 10, 1);
        dbPage.setRecords(List.of(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 0L)));
        when(pmTaskService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(project()));
        when(pmTaskStandardMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenThrow(new RuntimeException("simulated standards query failure"));

        Page<PmTaskVO> result = service.page(new PmTaskQueryDto(projectId, null, null, null, null,
                null, null, null, null, 1, 10));

        PmTaskVO vo = result.getRecords().get(0);
        assertEquals("PROJ-7", vo.key(), "聚合失败不影响列表基础字段");
        assertEquals(0, vo.standardsTotal(), "聚合失败降级为 0");
        assertEquals("待办", vo.statusName(), "其他聚合仍正常填充");
    }

    @Test
    void page_noFilters_usesDefaultPaging_andDataScopeOnly() {
        Page<PmTask> dbPage = new Page<>(1, 10, 0);
        dbPage.setRecords(List.of());
        when(pmTaskService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        Page<PmTaskVO> result = service.page(null);
        assertEquals(1, result.getPageNumber());
        assertEquals(10, result.getPageSize());
        assertTrue(result.getRecords().isEmpty());
        verify(projectPermissionService, never()).requireVisibleProject(any());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskService).page(any(Page.class), captor.capture());
        assertTrue(!captor.getValue().toSQL().contains("`project_id` ="),
                "不传 projectId 时不加项目条件（由数据权限过滤到我参与的所有项目）");
    }

    // ==================== POST /api/pm/task ====================

    @Test
    void create_success_defaultBacklog_allocatesNum_writesStandardsCasesAndSystemActivity() {
        PmTaskCreateDto dto = new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, " 新任务 ", null,
                "描述", null, null, null, null, null,
                List.of(new PmTaskStandardItemDto("lint 0 error", List.of(new PmTaskCaseItemDto("空密码返回401")))));
        when(pmTaskNoAllocator.allocate(projectId)).thenReturn(8);
        doAnswer(inv -> {
            ((PmTask) inv.getArgument(0)).setId(taskId);
            return true;
        }).when(pmTaskService).save(any(PmTask.class));
        doAnswer(inv -> {
            ((PmTaskStandard) inv.getArgument(0)).setId(UUID.randomUUID());
            return true;
        }).when(pmTaskStandardService).save(any(PmTaskStandard.class));
        doAnswer(inv -> {
            ((PmTaskCase) inv.getArgument(0)).setId(UUID.randomUUID());
            return true;
        }).when(pmTaskCaseService).save(any(PmTaskCase.class));
        PmTask saved = task(taskId, null, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        saved.setNum(8);
        saved.setTitle("新任务");
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(saved);

        PmTaskVO vo = service.create(dto);

        assertEquals(taskId, vo.id());
        assertEquals("PROJ-8", vo.key());
        assertEquals(PmStatus.BACKLOG, vo.status(), "status 缺省 backlog");
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_CREATE);
        verify(pmTaskNoAllocator).allocate(projectId);

        ArgumentCaptor<PmTask> taskCaptor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskService).save(taskCaptor.capture());
        PmTask inserted = taskCaptor.getValue();
        assertEquals(projectId, inserted.getProjectId());
        assertEquals(8, inserted.getNum());
        assertEquals("新任务", inserted.getTitle());
        assertEquals(PmStatus.BACKLOG, inserted.getStatus());
        assertEquals(3, inserted.getPriority(), "priority 缺省 3");
        assertEquals(accountId, inserted.getReporterId(), "reporterId=当前账户");
        // 初始标准/案例
        ArgumentCaptor<PmTaskStandard> standardCaptor = ArgumentCaptor.forClass(PmTaskStandard.class);
        verify(pmTaskStandardService).save(standardCaptor.capture());
        PmTaskStandard standard = standardCaptor.getValue();
        assertEquals(projectId, standard.getProjectId(), "projectId 冗余到子表");
        assertEquals(taskId, standard.getTaskId());
        assertEquals("lint 0 error", standard.getContent());
        assertEquals(PmStatus.PENDING, standard.getStatus());
        ArgumentCaptor<PmTaskCase> caseCaptor = ArgumentCaptor.forClass(PmTaskCase.class);
        verify(pmTaskCaseService).save(caseCaptor.capture());
        assertEquals(projectId, caseCaptor.getValue().getProjectId());
        assertEquals(standard.getId(), caseCaptor.getValue().getStandardId());
        assertEquals(PmStatus.PENDING, caseCaptor.getValue().getStatus());
        // 创建写一条 operation=system 活动
        verify(pmTaskActivityLog).appendSystem(taskId, projectId, "创建任务", null);
    }

    @Test
    void create_explicitStatusValidatedAgainstEffectiveStates() {
        PmTaskCreateDto invalid = new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", "nope", null, null,
                null, null, null, null, null);
        BusinessException exInvalid = assertThrows(BusinessException.class, () -> service.create(invalid));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exInvalid.getCode());
        verify(pmTaskService, never()).save(any(PmTask.class));

        // 生效状态集合从 pm_task_state 数据推导（todo 有效）
        when(pmTaskStateBizService.effectiveStates(projectId)).thenReturn(states());
        when(pmTaskNoAllocator.allocate(projectId)).thenReturn(9);
        doAnswer(inv -> {
            ((PmTask) inv.getArgument(0)).setId(taskId);
            return true;
        }).when(pmTaskService).save(any(PmTask.class));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, null, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 0L));
        PmTaskVO vo = service.create(new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", "todo", null, 2,
                null, null, null, 5, null));
        assertEquals(PmStatus.TODO, vo.status());
        ArgumentCaptor<PmTask> captor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskService).save(captor.capture());
        assertEquals(2, captor.getValue().getPriority());
        assertEquals(5, captor.getValue().getEstimate());
    }

    @Test
    void create_permissionDenied403_allocator404() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:task:create"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.TASK_CREATE);
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", null, null, null, null, null, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());

        org.mockito.Mockito.reset(projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(accountId);
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(project());
        when(pmTaskStateBizService.effectiveStates(projectId)).thenReturn(states());
        when(pmTaskNoAllocator.allocate(projectId))
                .thenThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"));
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", null, null, null, null, null, null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());
    }

    @Test
    void create_parentValidation_typeCompositionDepthAndSameProject() {
        // epic 父任务只能挂 story：挂 task → 400
        PmTask epic = task(UUID.randomUUID(), null, accountId, PmStatus.TYPE_EPIC, PmStatus.BACKLOG, 0L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(epic);
        BusinessException exType = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", null, null, null, null, epic.getId(), null,
                        null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exType.getCode());
        assertTrue(exType.getMessage().contains("不允许挂子任务类型"), exType.getMessage());

        // 父任务不属于当前项目 → 400
        PmTask otherProjectParent = task(UUID.randomUUID(), null, accountId, PmStatus.TYPE_STORY, PmStatus.BACKLOG, 0L);
        otherProjectParent.setProjectId(UUID.randomUUID());
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(otherProjectParent);
        BusinessException exProject = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", null, null, null, null,
                        otherProjectParent.getId(), null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exProject.getCode());

        // 层级深度：epic(1) → story(2) → task(3) → subtask(4) 允许；story 再挂 subtask 超 4 → 400
        UUID storyId = UUID.randomUUID();
        UUID epicId = UUID.randomUUID();
        PmTask story = task(storyId, null, accountId, PmStatus.TYPE_STORY, PmStatus.BACKLOG, 0L);
        story.setParentId(epicId);
        PmTask epicParent = task(epicId, null, accountId, PmStatus.TYPE_EPIC, PmStatus.BACKLOG, 0L);
        UUID taskL3Id = UUID.randomUUID();
        PmTask taskL3 = task(taskL3Id, null, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        taskL3.setParentId(storyId);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            QueryWrapper qw = inv.getArgument(0);
            String sql = qw.toSQL();
            for (UUID id : List.of(storyId, epicId, taskL3Id)) {
                if (sql.contains(id.toString())) {
                    if (id.equals(storyId)) return story;
                    if (id.equals(epicId)) return epicParent;
                    return taskL3;
                }
            }
            return null;
        });
        // task(3) 下挂 subtask(4) 合法（4 层）→ 可到 allocator
        when(pmTaskNoAllocator.allocate(projectId)).thenThrow(new BusinessException(ErrorCode.CONFLICT, "STOP"));
        BusinessException okDepth = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_SUBTASK, "t", null, null, null, null, taskL3Id,
                        null, null, null)));
        assertEquals("STOP", okDepth.getMessage());
        // 4 层 taskL3 下再挂（第 5 层）→ 400
        PmTask taskL4 = task(UUID.randomUUID(), null, accountId, PmStatus.TYPE_SUBTASK, PmStatus.BACKLOG, 0L);
        taskL4.setParentId(taskL3Id);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            QueryWrapper qw = inv.getArgument(0);
            String sql = qw.toSQL();
            for (UUID id : List.of(storyId, epicId, taskL3Id, taskL4.getId())) {
                if (sql.contains(id.toString())) {
                    if (id.equals(storyId)) return story;
                    if (id.equals(epicId)) return epicParent;
                    if (id.equals(taskL3Id)) return taskL3;
                    return taskL4;
                }
            }
            return null;
        });
        // 4 层（subtask）不可再挂子任务（类型组合 & 深度 ≤4 双重拒绝，400）
        BusinessException exDepth = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_SUBTASK, "t", null, null, null, null, taskL4.getId(),
                        null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exDepth.getCode());
        assertTrue(exDepth.getMessage().contains("不允许挂子任务类型"), exDepth.getMessage());
    }

    @Test
    void create_planAndAssigneeValidated() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        UUID planId = UUID.randomUUID();
        PmPlan otherProjectPlan = new PmPlan();
        otherProjectPlan.setId(planId);
        otherProjectPlan.setProjectId(UUID.randomUUID());
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(otherProjectPlan);
        BusinessException exPlan = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", null, null, null, null, null, planId,
                        null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exPlan.getCode());

        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException exAssignee = assertThrows(BusinessException.class, () -> service.create(
                new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "t", null, null, null, otherAccountId, null,
                        null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exAssignee.getCode());
        assertTrue(exAssignee.getMessage().contains("执行人必须是项目成员"), exAssignee.getMessage());
    }

    // ==================== PUT /api/pm/task/{id} ====================

    @Test
    void update_success_conditionalUpdateWritesDiffActivity() {
        PmTask existing = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 2L);
        PmTask fresh = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 3L);
        fresh.setTitle("新标题");
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing, fresh);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            PmTaskVO vo = service.update(taskId, new PmTaskUpdateDto(2L, "新标题", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.TODO, accountId, null, null, null));
            assertEquals("新标题", vo.title());
            assertEquals(PmStatus.TODO, vo.status());
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_EDIT);
        verify(chain).set(PM_TASK.TITLE, "新标题");
        verify(chain).set(PM_TASK.STATUS, PmStatus.TODO);
        verify(chain).set(PM_TASK.PRIORITY, 3);
        verify(chain).set(PM_TASK.DESCRIPTION, "原描述");
        verify(chain).set(PM_TASK.ASSIGNEE_ID, accountId);
        verify(chain).set(PM_TASK.PARENT_ID, null);
        verify(chain).set(PM_TASK.PLAN_ID, null);
        verify(chain).set(PM_TASK.ESTIMATE, null);
        java.util.List<Object> condValues = conditionValues(chain);
        assertTrue(condValues.contains(taskId) && condValues.contains(2L) && condValues.contains(0),
                "条件更新带 id + version=2 + deleted=0: " + condValues);
        verify(chain).update();
        // diff 活动：metadata 记 [{field,from,to}]（title + status）
        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_EDIT), eq(null),
                metaCaptor.capture(), eq(null), eq(null));
        String metadata = metaCaptor.getValue();
        assertTrue(metadata.contains("\"field\":\"title\"") && metadata.contains("\"from\":\"原任务\"")
                && metadata.contains("\"to\":\"新标题\""), "title diff: " + metadata);
        assertTrue(metadata.contains("\"field\":\"status\"") && metadata.contains("\"from\":\"backlog\"")
                && metadata.contains("\"to\":\"todo\""), "status diff: " + metadata);
    }

    @Test
    void update_zeroRows409_permission403_taskNotFound404() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 5L));
        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.update(taskId,
                    new PmTaskUpdateDto(0L, "t", null, PmStatus.TYPE_TASK, null, null, null, null, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "t", null, PmStatus.TYPE_TASK, null, null, null, null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:task:edit"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.TASK_EDIT);
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "t", null, PmStatus.TYPE_TASK, null, null, null, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
    }

    @Test
    void update_defaultMember_restrictedToAssigneeOrReporter_andCannotReassignOrMoveParent() {
        // 默认 project_member 且既非 assignee 亦非 reporter → 403
        when(projectPermissionService.roleCodeOf(accountId, projectId)).thenReturn(PmPermissionCodes.ROLE_PROJECT_MEMBER);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "新标题", null, PmStatus.TYPE_TASK, null, null, null, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
        assertTrue(ex403.getMessage().contains("仅任务执行人或创建者可编辑"), ex403.getMessage());

        // member 作为 assignee 可编辑基础字段
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L),
                        task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(0L, "新标题", null, PmStatus.TYPE_TASK, null, null,
                    accountId, null, null, null));
        }
        // member 不可转派 assignee
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException exReassign = assertThrows(BusinessException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "新标题", null, PmStatus.TYPE_TASK, null, null, otherAccountId, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exReassign.getCode());
        assertTrue(exReassign.getMessage().contains("转派"), exReassign.getMessage());

        // member 不可改 parent
        UUID parentId = UUID.randomUUID();
        BusinessException exParent = assertThrows(BusinessException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "新标题", null, PmStatus.TYPE_TASK, null, null, accountId, parentId, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exParent.getCode());
    }

    @Test
    void update_nonMemberRole_canReassignAndStatusValidated() {
        when(projectPermissionService.roleCodeOf(accountId, projectId)).thenReturn(PmPermissionCodes.ROLE_PROJECT_ADMIN);
        PmTask existing = task(taskId, otherAccountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.TODO, 1L));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProjectMember());
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(0L, "新标题", null, PmStatus.TYPE_TASK, null, "todo",
                    accountId, null, null, null));
        }
        verify(chain).set(PM_TASK.ASSIGNEE_ID, accountId);
        verify(chain).set(PM_TASK.STATUS, "todo");
        // 无效状态 → 400
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        BusinessException exStatus = assertThrows(BusinessException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "新标题", null, PmStatus.TYPE_TASK, null, "nope", null, null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exStatus.getCode());
    }

    // ==================== PUT /api/pm/task/{id}/status ====================

    @Test
    void changeStatus_success_conditionalUpdateAndEditActivityWithSessionModel() {
        PmTask existing = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.DONE, 2L));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            PmTaskVO vo = service.changeStatus(taskId, new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, "做完了",
                    "sess-1", "claude-sonnet-4.5"));
            assertEquals(PmStatus.DONE, vo.status());
        }
        verify(projectPermissionService).permissionsOf(accountId, projectId);
        verify(chain).set(PM_TASK.STATUS, PmStatus.DONE);
        java.util.List<Object> condValues = conditionValues(chain);
        assertTrue(condValues.contains(taskId) && condValues.contains(1L) && condValues.contains(0));
        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_EDIT), eq("做完了"),
                metaCaptor.capture(), eq("sess-1"), eq("claude-sonnet-4.5"));
        assertTrue(metaCaptor.getValue().contains("\"field\":\"status\"")
                && metaCaptor.getValue().contains("\"from\":\"backlog\"")
                && metaCaptor.getValue().contains("\"to\":\"done\""), metaCaptor.getValue());
    }

    @Test
    void changeStatus_invalidStatus400_zeroRows409_memberRestricted403() {
        PmTask existing = task(taskId, otherAccountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        BusinessException exInvalid = assertThrows(BusinessException.class, () -> service.changeStatus(taskId,
                new PmTaskStatusUpdateDto("nope", 0L, null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exInvalid.getCode());

        PmTask mine = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(mine);
        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class, () -> service.changeStatus(taskId,
                    new PmTaskStatusUpdateDto(PmStatus.DONE, 9L, null, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
        when(projectPermissionService.roleCodeOf(accountId, projectId)).thenReturn(PmPermissionCodes.ROLE_PROJECT_MEMBER);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.changeStatus(taskId,
                new PmTaskStatusUpdateDto(PmStatus.DONE, 0L, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode(), "默认 member 且非 assignee/创建者不能改状态");
    }

    // ==================== 状态推进权限（#112：pm:task:verify + assignee） ====================

    @Test
    void changeStatus_verifyOnly_assigneeCanAdvanceOwnTask() {
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        when(projectPermissionService.roleCodeOf(accountId, projectId))
                .thenReturn(PmPermissionCodes.ROLE_PROJECT_MEMBER);
        PmTask existing = task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.DONE, 2L));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            PmTaskVO vo = service.changeStatus(taskId,
                    new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, null, null, null));
            assertEquals(PmStatus.DONE, vo.status());
        }
        verify(projectPermissionService, never()).require(projectId, PmPermissionCodes.TASK_EDIT);
        verify(chain).update();
    }

    @Test
    void changeStatus_verifyOnly_nonAssigneeEvenIfReporterForbidden() {
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.changeStatus(taskId,
                new PmTaskStatusUpdateDto(PmStatus.DONE, 0L, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains(PmPermissionCodes.TASK_VERIFY), ex.getMessage());
    }

    @Test
    void changeStatus_apiKeyVerifyOnly_assigneeSucceeds() {
        bindApiKey(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_VERIFY));
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        PmTask existing = task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.DONE, 2L));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            assertEquals(PmStatus.DONE, service.changeStatus(taskId,
                    new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, null, null, null)).status());
        }
        verify(chain).update();
    }

    @Test
    void changeStatus_apiKeyVerifyOnly_nonAssigneeForbidden() {
        bindApiKey(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_VERIFY));
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.changeStatus(taskId,
                new PmTaskStatusUpdateDto(PmStatus.DONE, 0L, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void changeStatus_apiKeyWithoutAllowedStatusCode_forbidden() {
        bindApiKey(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_COMMENT));
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        ApiKeyAuthException ex = assertThrows(ApiKeyAuthException.class, () -> service.changeStatus(taskId,
                new PmTaskStatusUpdateDto(PmStatus.DONE, 0L, null, null, null)));
        assertEquals(ApiKeyAuth.CODE_FORBIDDEN, ex.getStatus());
        assertTrue(ex.getMessage().contains(PmPermissionCodes.TASK_EDIT)
                && ex.getMessage().contains(PmPermissionCodes.TASK_VERIFY), ex.getMessage());
    }

    @Test
    void update_apiKeyVerifyOnly_neverOpensFieldEditing() {
        bindApiKey(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_VERIFY));
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        doThrow(ApiKeyAuthException.forbidden("API Key 无此接口权限码: pm:task:edit"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.TASK_EDIT);

        ApiKeyAuthException ex = assertThrows(ApiKeyAuthException.class, () -> service.update(taskId,
                new PmTaskUpdateDto(0L, "越权改标题", null, PmStatus.TYPE_TASK, null, null, null, null, null, null)));
        assertEquals(ApiKeyAuth.CODE_FORBIDDEN, ex.getStatus());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_EDIT);
    }

    // ==================== DELETE /api/pm/task/{id} ====================

    @Test
    void delete_success_logicalDeleteWithVersionAndActivity() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 3L));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            assertTrue(service.delete(taskId, new DeletePmTaskReq(3L)));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_DELETE);
        verify(chain).set(PM_TASK.DELETED, 1);
        verify(chain).set(eq(PM_TASK.DELETE_TIME), any());
        java.util.List<Object> condValues = conditionValues(chain);
        assertTrue(condValues.contains(taskId) && condValues.contains(3L) && condValues.contains(0));
        verify(chain).update();
        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_EDIT), eq("删除任务"),
                metaCaptor.capture(), eq(null), eq(null));
        assertTrue(metaCaptor.getValue().contains("\"field\":\"deleted\""), metaCaptor.getValue());
    }

    @Test
    void delete_zeroRows409_notFound404_forbidden403() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class,
                    () -> service.delete(taskId, new DeletePmTaskReq(7L)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
        }
        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.delete(taskId, new DeletePmTaskReq(0L)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:task:delete"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.TASK_DELETE);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.delete(taskId, new DeletePmTaskReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
    }

    // ==================== POST /api/pm/task/{id}/comments-with-status ====================

    @Test
    void commentWithStatus_allEmpty400() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                new PmTaskCommentWithStatusDto(null, null, null, null, null, null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
    }

    @Test
    void commentWithStatus_commentOnly_requiresCommentPermission_andWritesCommentActivity() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        PmTaskActivity comment = activity(PmStatus.OP_COMMENT);
        when(pmTaskActivityLog.append(taskId, projectId, PmStatus.OP_COMMENT, "进展", null, "s", "m"))
                .thenReturn(comment);
        PmTaskDetailVO detail = new PmTaskDetailVO(null, List.of(), null, null);
        when(pmTaskViewAssembler.assembleDetail(any(), any())).thenReturn(detail);

        PmTaskDetailVO vo = service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto("进展", null, null,
                null, null, null, "s", "m"));

        assertEquals(detail, vo);
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_COMMENT);
        verify(projectPermissionService, never()).require(projectId, PmPermissionCodes.TASK_EDIT);
        verify(projectPermissionService, never()).require(projectId, PmPermissionCodes.TASK_VERIFY);
        verify(pmTaskActivityLog).append(taskId, projectId, PmStatus.OP_COMMENT, "进展", null, "s", "m");
        verify(pmTaskAttachmentBizService, never()).linkFiles(any(), any(), any(), anyList());
    }

    @Test
    void commentWithStatus_statusOnly_verifyOnlyAssigneeSucceeds_nonAssigneeForbidden() {
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_VERIFY));
        PmTask mine = task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 3L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(mine, task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.DONE, 4L));
        when(pmTaskViewAssembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(null, null, null, PmStatus.DONE,
                    null, 3L, null, null));
        }
        verify(chain).set(PM_TASK.STATUS, PmStatus.DONE);
        verify(projectPermissionService, never()).require(projectId, PmPermissionCodes.TASK_EDIT);

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 3L));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                new PmTaskCommentWithStatusDto(null, null, null, PmStatus.DONE, null, 3L, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void commentWithStatus_assigneeWithCommentAndVerify_apiKeySucceeds() {
        bindApiKey(Set.of(PmPermissionCodes.MODULE_ACCESS,
                PmPermissionCodes.TASK_COMMENT, PmPermissionCodes.TASK_VERIFY));
        when(projectPermissionService.permissionsOf(accountId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_COMMENT, PmPermissionCodes.TASK_VERIFY));
        PmTask mine = task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 5L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(mine, task(taskId, accountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.DONE, 6L));
        when(pmTaskViewAssembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto("已修复并自测", null, null,
                    PmStatus.DONE, null, 5L, null, null));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_COMMENT);
        verify(projectPermissionService, never()).require(projectId, PmPermissionCodes.TASK_EDIT);
        verify(chain).set(PM_TASK.STATUS, PmStatus.DONE);
    }

    @Test
    void commentWithStatus_statusAndStandardsAndEvidence_inSameTransaction() {
        PmTask existing = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 4L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.DONE, 5L));
        UUID standardId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        PmTaskStandard standard = new PmTaskStandard();
        standard.setId(standardId);
        standard.setTaskId(taskId);
        standard.setStatus(PmStatus.PENDING);
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard);
        when(pmTaskAttachmentBizService.fileNameOf(fileId)).thenReturn("shot.png");
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto("验完了，通过",
                    List.of(fileId), List.of(new PmStandardEvidenceDto(standardId, fileId)), PmStatus.DONE,
                    List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), 4L, "s1", "m1"));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_COMMENT);
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_VERIFY);
        verify(chain).set(PM_TASK.STATUS, PmStatus.DONE);
        verify(chain).update();
        // 状态 edit 活动
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_EDIT), eq(null),
                anyString(), eq("s1"), eq("m1"));
        // 标准勾选
        verify(pmTaskStandardBizService).applyStatuses(eq(taskId), eq(projectId), anyList(), eq("s1"), eq("m1"));
        // 证据挂 owner_type=standard + attachment 活动
        verify(pmTaskAttachmentBizService).linkFiles(projectId, PmStatus.OWNER_STANDARD, standardId, List.of(fileId));
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_ATTACHMENT), eq(null),
                eq(PmTaskActivityLog.attachmentMetadata(PmStatus.OWNER_STANDARD, standardId, "shot.png")),
                eq("s1"), eq("m1"));
        // 评论活动 + 附件挂 owner_type=activity
        verify(pmTaskActivityLog, times(1)).append(eq(taskId), eq(projectId), eq(PmStatus.OP_COMMENT), eq("验完了，通过"),
                eq(null), eq("s1"), eq("m1"));
        verify(pmTaskAttachmentBizService).linkFiles(eq(projectId), eq(PmStatus.OWNER_ACTIVITY), any(UUID.class),
                eq(List.of(fileId)));
    }

    @Test
    void commentWithStatus_statusRequiresVersion_andZeroRows409_andCannotSelfApproveOtherMember() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException exNoVersion = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                new PmTaskCommentWithStatusDto(null, null, null, PmStatus.DONE, null, null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exNoVersion.getCode());
        assertTrue(exNoVersion.getMessage().contains("version"), exNoVersion.getMessage());

        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                    new PmTaskCommentWithStatusDto("note", null, null, PmStatus.DONE, null, 0L, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
        // 默认 member 非 assignee/创建者改状态 → 403
        when(projectPermissionService.roleCodeOf(accountId, projectId)).thenReturn(PmPermissionCodes.ROLE_PROJECT_MEMBER);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, otherAccountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        BusinessException exMember = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                new PmTaskCommentWithStatusDto(null, null, null, PmStatus.DONE, null, 0L, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exMember.getCode());
    }

    @Test
    void commentWithStatus_standardNotInTask400_andRequiresVerifyForStandards() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        PmTaskStandard otherTaskStandard = new PmTaskStandard();
        otherTaskStandard.setId(UUID.randomUUID());
        otherTaskStandard.setTaskId(UUID.randomUUID());
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(otherTaskStandard);
        BusinessException exStd = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                new PmTaskCommentWithStatusDto(null, null, null, null,
                        List.of(new PmStandardStatusUpdateDto(otherTaskStandard.getId(), PmStatus.PASSED, 0L)),
                        null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exStd.getCode());
        assertTrue(exStd.getMessage().contains("验收标准不存在"), exStd.getMessage());

        // 只有 evidence：需 pm:task:verify
        UUID standardId = UUID.randomUUID();
        PmTaskStandard standard = new PmTaskStandard();
        standard.setId(standardId);
        standard.setTaskId(taskId);
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard);
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:task:verify"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.TASK_VERIFY);
        BusinessException exVerify = assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                new PmTaskCommentWithStatusDto(null, null, List.of(new PmStandardEvidenceDto(standardId, UUID.randomUUID())),
                        null, null, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exVerify.getCode());
    }

    @Test
    void commentWithStatus_standardsOnly_noCommentPermissionNeeded() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));
        UUID standardId = UUID.randomUUID();
        PmTaskStandard standard = new PmTaskStandard();
        standard.setId(standardId);
        standard.setTaskId(taskId);
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard);
        PmTaskDetailVO detail = new PmTaskDetailVO(null, List.of(), null, null);
        when(pmTaskViewAssembler.assembleDetail(any(), any())).thenReturn(detail);

        service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(null, null, null, null,
                List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), null, null, null));

        verify(projectPermissionService, never()).require(projectId, PmPermissionCodes.TASK_COMMENT);
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_VERIFY);
        verify(pmTaskStandardBizService).applyStatuses(eq(taskId), eq(projectId), anyList(), eq(null), eq(null));
        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());
    }

    // ==================== §5.3 并发验收（顺序模拟） ====================

    @Test
    void acceptance_concurrentSameVersionUpdate_onlyOneSucceeds_other409() {
        // 两个请求（不同 key）都读到 version=0：第一个成功（version→1）；第二个带旧 version=0 条件更新命中 0 行 → 409
        PmTask v0 = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L);
        PmTask v1 = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.TODO, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(v0, v1);
        UpdateChain<PmTask> firstChain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(firstChain);
            PmTaskVO first = service.update(taskId, new PmTaskUpdateDto(0L, "A", null, PmStatus.TYPE_TASK, null,
                    PmStatus.TODO, null, null, null, null));
            assertEquals(PmStatus.TODO, first.status(), "第一方成功");
        }
        // 第二方仍带 version=0（读到的是旧 version）：条件更新 0 行 → 409
        UpdateChain<PmTask> secondChain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(secondChain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.update(taskId,
                    new PmTaskUpdateDto(0L, "B", null, PmStatus.TYPE_TASK, null, PmStatus.TODO, null, null, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
    }

    // ==================== PM 任务通知触发（item 129） ====================

    @Test
    void create_withAssignee_publishesAssigned() {
        when(pmTaskNoAllocator.allocate(projectId)).thenReturn(8);
        doAnswer(inv -> {
            ((PmTask) inv.getArgument(0)).setId(taskId);
            return true;
        }).when(pmTaskService).save(any(PmTask.class));
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(new PmProjectMember());
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));

        service.create(new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "新任务", null, null, null,
                otherAccountId, null, null, null, null));

        ArgumentCaptor<PmTask> captor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskNotificationPublisher).publishAssigned(captor.capture(), eq(accountId));
        assertEquals(otherAccountId, captor.getValue().getAssigneeId());
        assertEquals(accountId, captor.getValue().getReporterId());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void create_withoutAssignee_doesNotPublish() {
        when(pmTaskNoAllocator.allocate(projectId)).thenReturn(8);
        doAnswer(inv -> {
            ((PmTask) inv.getArgument(0)).setId(taskId);
            return true;
        }).when(pmTaskService).save(any(PmTask.class));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, null, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 0L));

        service.create(new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "新任务", null, null, null,
                null, null, null, null, null));

        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void update_titleOnly_publishesEdited() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "新标题", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.BACKLOG, otherAccountId, null, null, null));
        }

        ArgumentCaptor<PmTask> captor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskNotificationPublisher).publishEdited(captor.capture(), eq(accountId), eq(List.of("title")));
        assertEquals("新标题", captor.getValue().getTitle());
        assertEquals(2L, captor.getValue().getVersion());
        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void update_assigneeChange_publishesAssignedOnly_withNewAssignee() {
        PmTask existing = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(new PmProjectMember());
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "新标题", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.BACKLOG, otherAccountId, null, null, null));
        }

        ArgumentCaptor<PmTask> captor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskNotificationPublisher).publishAssigned(captor.capture(), eq(accountId));
        assertEquals(otherAccountId, captor.getValue().getAssigneeId());
        assertEquals(accountId, captor.getValue().getReporterId());
        assertEquals(2L, captor.getValue().getVersion());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void update_statusChange_publishesStatusOnly_withChineseLabels() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "新标题", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.TODO, otherAccountId, null, null, null));
        }

        verify(pmTaskNotificationPublisher).publishStatusChanged(any(PmTask.class), eq(accountId),
                eq(PmStatus.BACKLOG), eq(PmStatus.TODO), eq("待规划"), eq("待办"));
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
    }

    @Test
    void update_clearAssignee_publishesEditedNotAssigned() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "原任务", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.BACKLOG, null, null, null, null));
        }

        verify(pmTaskNotificationPublisher).publishEdited(any(PmTask.class), eq(accountId),
                eq(List.of("assigneeId")));
        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
    }

    @Test
    void update_noFieldChange_doesNotPublish() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "原任务", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.BACKLOG, otherAccountId, null, null, null));
        }

        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void update_conflict_doesNotPublish() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            assertThrows(BusinessException.class, () -> service.update(taskId,
                    new PmTaskUpdateDto(1L, "新标题", "原描述", PmStatus.TYPE_TASK, 3, PmStatus.BACKLOG,
                            otherAccountId, null, null, null)));
        }

        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void changeStatus_publishesStatusChangedWithLabels() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.changeStatus(taskId, new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, null, null, null));
        }

        ArgumentCaptor<PmTask> captor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskNotificationPublisher).publishStatusChanged(captor.capture(), eq(accountId),
                eq(PmStatus.BACKLOG), eq(PmStatus.DONE), eq("待规划"), eq("已完成"));
        assertEquals(PmStatus.DONE, captor.getValue().getStatus());
        assertEquals(2L, captor.getValue().getVersion());
    }

    @Test
    void changeStatus_sameStatusWithNote_publishesComment() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        PmTaskActivity commentActivity = activity(PmStatus.OP_COMMENT);
        when(pmTaskActivityLog.append(taskId, projectId, PmStatus.OP_COMMENT, "备注", null, null, null))
                .thenReturn(commentActivity);

        service.changeStatus(taskId, new PmTaskStatusUpdateDto(PmStatus.BACKLOG, 1L, "备注", null, null));

        verify(pmTaskNotificationPublisher).publishCommented(existing, accountId, commentActivity.getId());
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void changeStatus_labelLookupFailure_fallsBackToCodesWithoutFailingBusiness() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.DONE, 2L));
        when(pmTaskStateBizService.effectiveStates(projectId))
                .thenReturn(states())
                .thenThrow(new RuntimeException("simulated label lookup failure"));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            PmTaskVO vo = service.changeStatus(taskId,
                    new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, null, null, null));
            assertEquals(PmStatus.DONE, vo.status());
        }

        verify(pmTaskNotificationPublisher).publishStatusChanged(any(PmTask.class), eq(accountId),
                eq(PmStatus.BACKLOG), eq(PmStatus.DONE), eq(PmStatus.BACKLOG), eq(PmStatus.DONE));
    }

    @Test
    void commentWithStatus_commentAndStatus_publishesTwoIndependentEvents() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        PmTaskActivity commentActivity = activity(PmStatus.OP_COMMENT);
        when(pmTaskActivityLog.append(eq(taskId), eq(projectId), eq(PmStatus.OP_COMMENT), eq("进展"),
                eq(null), eq(null), eq(null))).thenReturn(commentActivity);
        when(pmTaskViewAssembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto("进展", null, null,
                    PmStatus.DONE, null, 1L, null, null));
        }

        ArgumentCaptor<PmTask> captor = ArgumentCaptor.forClass(PmTask.class);
        verify(pmTaskNotificationPublisher).publishStatusChanged(captor.capture(), eq(accountId),
                eq(PmStatus.BACKLOG), eq(PmStatus.DONE), eq("待规划"), eq("已完成"));
        assertEquals(PmStatus.DONE, captor.getValue().getStatus());
        assertEquals(2L, captor.getValue().getVersion());
        verify(pmTaskNotificationPublisher).publishCommented(any(PmTask.class), eq(accountId),
                eq(commentActivity.getId()));
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void commentWithStatus_commentOnly_publishesComment() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L));
        PmTaskActivity commentActivity = activity(PmStatus.OP_COMMENT);
        when(pmTaskActivityLog.append(eq(taskId), eq(projectId), eq(PmStatus.OP_COMMENT), eq("进展"),
                eq(null), eq(null), eq(null))).thenReturn(commentActivity);
        when(pmTaskViewAssembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));

        service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto("进展", null, null,
                null, null, null, null, null));

        verify(pmTaskNotificationPublisher).publishCommented(any(PmTask.class), eq(accountId),
                eq(commentActivity.getId()));
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void commentWithStatus_statusOnly_publishesStatus() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L));
        when(pmTaskViewAssembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(null, null, null,
                    PmStatus.DONE, null, 1L, null, null));
        }

        verify(pmTaskNotificationPublisher).publishStatusChanged(any(PmTask.class), eq(accountId),
                eq(PmStatus.BACKLOG), eq(PmStatus.DONE), eq("待规划"), eq("已完成"));
        verify(pmTaskNotificationPublisher, never()).publishCommented(any(), any(), any());
    }

    @Test
    void commentWithStatus_standardsOnly_doesNotPublish() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L));
        UUID standardId = UUID.randomUUID();
        PmTaskStandard standard = new PmTaskStandard();
        standard.setId(standardId);
        standard.setTaskId(taskId);
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard);
        when(pmTaskViewAssembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));

        service.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(null, null, null, null,
                List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), null, null, null));

        verify(pmTaskNotificationPublisher, never()).publishCommented(any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void commentWithStatus_conflict_doesNotPublish() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L));
        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            assertThrows(BusinessException.class, () -> service.commentWithStatus(taskId,
                    new PmTaskCommentWithStatusDto("进展", null, null, PmStatus.DONE, null,
                            1L, null, null)));
        }

        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishCommented(any(), any(), any());
    }

    @Test
    void update_newAssigneeWithStatusAndTitleChange_publishesAssignedOnly() {
        PmTask existing = task(taskId, accountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(new PmProjectMember());
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "新标题", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.TODO, otherAccountId, null, null, null));
        }

        verify(pmTaskNotificationPublisher).publishAssigned(any(PmTask.class), eq(accountId));
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void update_clearAssigneeWithStatusAndTitleChange_publishesStatusOnly() {
        PmTask existing = task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            service.update(taskId, new PmTaskUpdateDto(1L, "新标题", "原描述", PmStatus.TYPE_TASK,
                    3, PmStatus.TODO, null, null, null, null));
        }

        verify(pmTaskNotificationPublisher).publishStatusChanged(any(PmTask.class), eq(accountId),
                eq(PmStatus.BACKLOG), eq(PmStatus.TODO), eq("待规划"), eq("待办"));
        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }

    @Test
    void changeStatus_sameStatusWithoutNote_doesNotPublish() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, otherAccountId, accountId, PmStatus.TYPE_TASK, PmStatus.BACKLOG, 1L));

        service.changeStatus(taskId, new PmTaskStatusUpdateDto(PmStatus.BACKLOG, 1L, null, null, null));

        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishAssigned(any(), any());
        verify(pmTaskNotificationPublisher, never()).publishStatusChanged(
                any(), any(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishEdited(any(), any(), anyList());
    }
}
