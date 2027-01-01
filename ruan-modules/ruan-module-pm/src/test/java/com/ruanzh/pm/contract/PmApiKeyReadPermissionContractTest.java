package com.ruanzh.pm.contract;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.controller.PmBadCaseController;
import com.ruanzh.pm.controller.PmMemberController;
import com.ruanzh.pm.controller.PmPlanController;
import com.ruanzh.pm.controller.PmProjectController;
import com.ruanzh.pm.controller.PmTaskController;
import com.ruanzh.pm.controller.PmTaskStateController;
import com.ruanzh.pm.dao.PmBadCaseMapper;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberManageMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmBadCase;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.vo.PmTaskContextVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmBadCaseService;
import com.ruanzh.pm.service.PmPlanService;
import com.ruanzh.pm.service.PmProjectMemberManageService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.PmProjectService;
import com.ruanzh.pm.service.PmTaskActivityService;
import com.ruanzh.pm.service.PmTaskCaseService;
import com.ruanzh.pm.service.PmTaskService;
import com.ruanzh.pm.service.PmTaskStandardService;
import com.ruanzh.pm.service.PmTaskStateService;
import com.ruanzh.pm.service.biz.PmBadCaseBizService;
import com.ruanzh.pm.service.biz.PmPlanBizService;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberManageBizService;
import com.ruanzh.pm.service.biz.PmProjectOverviewBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.pm.service.biz.PmTaskNotificationPublisher;
import com.ruanzh.pm.service.biz.PmTaskStateBizService;
import com.ruanzh.pm.service.biz.PmTaskViewAssembler;
import com.ruanzh.pm.util.PmTaskNoAllocator;
import com.ruanzh.pm.service.biz.PmAccountNameResolver;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.web.config.GlobalExceptionHandler;
import com.ruanzh.web.config.GlobalResponseWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API Key 细粒度读权限码 HTTP 契约（真实 Controller → BizService → ProjectPermissionService 链路，
 * 含 order95 {@link RequirePermissionInterceptor} 与 {@link GlobalExceptionHandler}）：
 * <ul>
 *     <li>仅勾 {@code pm:module:access} 的 READ key 调全部 V28 有读码的 GET 端点 → 403；</li>
 *     <li>加勾 {@code pm:badcase:read} / {@code pm:task:read} / {@code pm:member:read} → 对应 GET 200；</li>
 *     <li>API Key 不传 {@code projectId} 的列表检索 → 403（防跨项目空筛选读取）；</li>
 *     <li>web 会话维持原行为（不传 projectId 的 Bad Case 检索 200）。</li>
 * </ul>
 *
 * <p>项目角色权限来自 {@link PmPermissionCodes#PROJECT_CODES} 常量（V28 30 个 + V30 3 个读码），不写死名单。
 * 同时覆盖 V30 补齐的 plans / statuses / project detail / project page 四个 GET 与 API Key 空 projectId 拒绝。</p>
 */
class PmApiKeyReadPermissionContractTest {

    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();
    private final UUID permissionId = UUID.randomUUID();
    private LoginAccount account;

    private Object[] controllers;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(false);
        account.setPermissions(Set.of(PmPermissionCodes.MODULE_ACCESS));

        PmProjectMapper pmProjectMapper = mock(PmProjectMapper.class);
        PmProjectMemberMapper pmProjectMemberMapper = mock(PmProjectMemberMapper.class);
        SysRoleMapper sysRoleMapper = mock(SysRoleMapper.class);
        SysRolePermissionMapper sysRolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysPermissionMapper sysPermissionMapper = mock(SysPermissionMapper.class);
        ProjectPermissionService permissionService = new ProjectPermissionService(
                pmProjectMapper, pmProjectMemberMapper, sysRoleMapper, sysRolePermissionMapper,
                sysPermissionMapper, new ConcurrentMapCacheManager(ProjectPermissionService.PERMISSION_CACHE_NAME));

        // 项目成员 + 有效项目角色 + V28 项目域权限码集合
        PmProjectMember member = new PmProjectMember();
        member.setAccountId(accountId);
        member.setProjectId(projectId);
        member.setRoleId(roleId);
        when(pmProjectMemberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(member);
        PmProject project = new PmProject();
        project.setId(projectId);
        project.setKey("PROJ");
        project.setName("项目");
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project);
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(project));
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setScope("project");
        role.setStatus(1);
        role.setRoleCode(PmPermissionCodes.ROLE_PROJECT_MEMBER);
        when(sysRoleMapper.selectOneById(roleId)).thenReturn(role);
        SysRolePermission link = new SysRolePermission();
        link.setRoleId(roleId);
        link.setPermissionId(permissionId);
        when(sysRolePermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(link));
        List<SysPermission> permissions = new ArrayList<>();
        for (String code : PmPermissionCodes.PROJECT_CODES) {
            SysPermission permission = new SysPermission();
            permission.setId(permissionId);
            permission.setPermissionCode(code);
            permission.setStatus(1);
            permissions.add(permission);
        }
        when(sysPermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(permissions);

        PmBadCaseMapper pmBadCaseMapper = mock(PmBadCaseMapper.class);
        when(pmBadCaseMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.<PmBadCase>of());
        PmBadCaseBizService badCaseBizService = new PmBadCaseBizService(
                mock(PmBadCaseService.class), pmBadCaseMapper, permissionService);

        PmTaskMapper pmTaskMapper = mock(PmTaskMapper.class);
        PmTask task = new PmTask();
        task.setId(taskId);
        task.setProjectId(projectId);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task);
        PmTaskService pmTaskService = mock(PmTaskService.class);
        when(pmTaskService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(new Page<>());
        PmTaskActivityMapper pmTaskActivityMapper = mock(PmTaskActivityMapper.class);
        when(pmTaskActivityMapper.paginate(any(), any())).thenReturn(new Page<>());
        PmTaskActivityBizService activityBizService = new PmTaskActivityBizService(
                pmTaskActivityMapper, pmTaskMapper, mock(com.ruanzh.pm.service.biz.PmTaskAttachmentBizService.class),
                mock(com.ruanzh.pm.service.biz.PmTaskActivityLog.class),
                mock(com.ruanzh.pm.service.biz.PmAccountNameResolver.class), permissionService,
                mock(PmTaskNotificationPublisher.class));
        PmTaskViewAssembler assembler = mock(PmTaskViewAssembler.class);
        when(assembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));
        when(assembler.assembleContext(any(), any()))
                .thenReturn(new PmTaskContextVO(null, List.of(), null, null, List.of(), List.of(), List.of(), List.of()));
        PmTaskBizService taskBizService = new PmTaskBizService(
                pmTaskService, pmTaskMapper, mock(PmTaskStandardService.class), mock(PmTaskCaseService.class),
                mock(com.ruanzh.pm.dao.PmTaskStandardMapper.class), pmProjectMapper,
                mock(com.ruanzh.pm.dao.PmPlanMapper.class), pmProjectMemberMapper,
                mock(PmTaskNoAllocator.class), mock(com.ruanzh.pm.service.biz.PmTaskStateBizService.class),
                mock(com.ruanzh.pm.service.biz.PmTaskStandardBizService.class), activityBizService,
                mock(com.ruanzh.pm.service.biz.PmTaskAttachmentBizService.class),
                mock(com.ruanzh.pm.service.biz.PmTaskActivityLog.class), assembler, permissionService,
                mock(PmTaskNotificationPublisher.class), mock(PmAccountNameResolver.class));

        PmProjectMemberMapper pmProjectMemberMapperForBiz = pmProjectMemberMapper;
        PmProjectMemberBizService memberBizService = new PmProjectMemberBizService(
                mock(PmProjectMemberService.class), pmProjectMemberMapperForBiz, pmProjectMapper,
                sysRoleMapper, mock(com.ruanzh.pm.service.biz.PmAccountNameResolver.class), permissionService);
        PmProjectMemberManageMapper manageMapper = mock(PmProjectMemberManageMapper.class);
        when(manageMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.<com.ruanzh.pm.entity.PmProjectMemberManage>of());
        PmProjectMemberManageBizService manageBizService = new PmProjectMemberManageBizService(
                mock(PmProjectMemberManageService.class), manageMapper, mock(PmProjectMemberService.class),
                pmProjectMemberMapperForBiz, pmProjectMapper, sysRoleMapper,
                mock(com.ruanzh.pm.service.biz.PmAccountNameResolver.class), permissionService,
                memberBizService, null, mock(com.ruanzh.sys.dao.SysAccountMapper.class));

        PmPlanMapper pmPlanMapper = mock(PmPlanMapper.class);
        when(pmPlanMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        PmPlanBizService planBizService = new PmPlanBizService(
                mock(PmPlanService.class), pmPlanMapper, permissionService);

        PmTaskStateMapper pmTaskStateMapper = mock(PmTaskStateMapper.class);
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        PmTaskStateBizService taskStateBizService = new PmTaskStateBizService(
                mock(PmTaskStateService.class), pmTaskStateMapper, permissionService);

        PmProjectService pmProjectService = mock(PmProjectService.class);
        Page<PmProject> projectPage = new Page<>();
        projectPage.setRecords(List.of(project));
        when(pmProjectService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(projectPage);
        PmProjectBizService projectBizService = new PmProjectBizService(
                pmProjectService, pmProjectMapper, mock(PmProjectMemberService.class),
                mock(PmTaskStateService.class), pmTaskStateMapper, sysRoleMapper, permissionService,
                pmProjectMemberMapper, pmTaskMapper);
        PmProjectOverviewBizService overviewBizService = new PmProjectOverviewBizService(
                permissionService, taskStateBizService, pmTaskMapper, pmBadCaseMapper, pmTaskActivityMapper);

        controllers = new Object[]{
                new PmBadCaseController(badCaseBizService),
                new PmTaskController(taskBizService, activityBizService),
                new PmMemberController(memberBizService, manageBizService),
                new PmPlanController(planBizService),
                new PmTaskStateController(taskStateBizService),
                new PmProjectController(projectBizService, overviewBizService)
        };
        mockMvc = MockMvcBuilders.standaloneSetup(controllers)
                .addInterceptors(apiKeyAuth(Set.of(PmPermissionCodes.MODULE_ACCESS)))
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    /** 按 key 允许集合重建 MockMvc，共用同一批 BizService/Mapper 桩。 */
    private MockMvc withKeyCodes(Set<String> allowedCodes) {
        return MockMvcBuilders.standaloneSetup(controllers)
                .addInterceptors(apiKeyAuth(allowedCodes))
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
    }

    private HandlerInterceptor apiKeyAuth(Set<String> allowedCodes) {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
                MockHttpServletRequest servletRequest = (MockHttpServletRequest) request;
                servletRequest.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
                servletRequest.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                        new ApiKeyIdentity(UUID.randomUUID(), "pk_contract_check", accountId, account, allowedCodes));
                return new RequirePermissionInterceptor().preHandle(request, response, handler);
            }
        };
    }

    private HandlerInterceptor webAuth() {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, false));
                return new RequirePermissionInterceptor().preHandle(request, response, handler);
            }
        };
    }

    private static final String BAD_CASE_URL = "/api/pm/bad-case?projectId=";
    private static final String TASK_PAGE_URL = "/api/pm/task?projectId=";

    @Test
    void onlyModuleAccessKey_allReadEndpointsReturn403() throws Exception {
        String base = BAD_CASE_URL + projectId;
        mockMvc.perform(get(base)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/bad-case"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(TASK_PAGE_URL + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/task"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/task/" + taskId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/task/" + taskId + "/context"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/task/" + taskId + "/activities"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/project/" + projectId + "/members"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/pm/project/" + projectId + "/overview"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void addBadCaseReadKey_badCaseGet200_butOtherReadsStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.BADCASE_READ));
        mvc.perform(get(BAD_CASE_URL + projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/bad-case"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(TASK_PAGE_URL + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get("/api/pm/project/" + projectId + "/members"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void addTaskReadKey_taskGets200_butBadCaseAndMembersStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_READ));
        mvc.perform(get(TASK_PAGE_URL + projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/task/" + taskId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/task/" + taskId + "/context"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/task/" + taskId + "/activities"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/task"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(BAD_CASE_URL + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get("/api/pm/project/" + projectId + "/members"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void addMemberReadKey_memberGets200_butBadCaseAndTasksStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.MEMBER_READ));
        mvc.perform(get("/api/pm/project/" + projectId + "/members"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(BAD_CASE_URL + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(TASK_PAGE_URL + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void webSession_noProjectIdBadCaseSearch_unchanged200() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controllers)
                .addInterceptors(webAuth())
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
        mvc.perform(get("/api/pm/bad-case"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(TASK_PAGE_URL + projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/project/" + projectId + "/members"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
    }

    // ==================== V30：plans / statuses / project 细粒度读码 ====================

    private static final String PROJECT_API_BASE = "/api/pm/project/";
    private static final String PLAN_PAGE_SUFFIX = "/plans";
    private static final String STATUS_SUFFIX = "/statuses";
    private static final String PROJECT_PAGE_URL = "/api/pm/project";

    @Test
    void onlyModuleAccessKey_v30ReadGetsAll403_includingNullProjectIdPage() throws Exception {
        String base = PROJECT_API_BASE + projectId;
        mockMvc.perform(get(base + PLAN_PAGE_SUFFIX))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(base + STATUS_SUFFIX))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(PROJECT_PAGE_URL + "/" + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(PROJECT_PAGE_URL).param("projectId", projectId.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(PROJECT_PAGE_URL))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void addPlanReadKey_onlyPlans200_otherNewReadsStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.PLAN_READ));
        mvc.perform(get(PROJECT_API_BASE + projectId + PLAN_PAGE_SUFFIX))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_API_BASE + projectId + STATUS_SUFFIX))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_PAGE_URL + "/" + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_PAGE_URL).param("projectId", projectId.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_API_BASE + projectId + "/overview"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void addTaskStateReadKey_onlyStatuses200_otherNewReadsStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_STATE_READ));
        mvc.perform(get(PROJECT_API_BASE + projectId + STATUS_SUFFIX))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_API_BASE + projectId + PLAN_PAGE_SUFFIX))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_PAGE_URL + "/" + projectId))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_PAGE_URL).param("projectId", projectId.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_API_BASE + projectId + "/overview"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void addProjectReadKey_detailAndProjectPageWithProjectId200_butNullProjectIdStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.PROJECT_READ));
        mvc.perform(get(PROJECT_PAGE_URL + "/" + projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_PAGE_URL).param("projectId", projectId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_API_BASE + projectId + "/overview"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        // 即使已勾 pm:project:read，API Key 调 GET /api/pm/project 不传 projectId 仍 403
        mvc.perform(get(PROJECT_PAGE_URL))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_API_BASE + projectId + PLAN_PAGE_SUFFIX))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(get(PROJECT_API_BASE + projectId + STATUS_SUFFIX))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void allThreeNewReadCodesKey_allFourGets200_pageWithoutProjectIdStill403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.MODULE_ACCESS,
                PmPermissionCodes.PLAN_READ, PmPermissionCodes.TASK_STATE_READ, PmPermissionCodes.PROJECT_READ));
        mvc.perform(get(PROJECT_API_BASE + projectId + PLAN_PAGE_SUFFIX))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_API_BASE + projectId + STATUS_SUFFIX))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_PAGE_URL + "/" + projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_PAGE_URL).param("projectId", projectId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_PAGE_URL))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void webSession_v30ReadEndpointsWithOrWithoutProjectId_unchanged200() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controllers)
                .addInterceptors(webAuth())
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
        mvc.perform(get(PROJECT_API_BASE + projectId + PLAN_PAGE_SUFFIX))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_API_BASE + projectId + STATUS_SUFFIX))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_PAGE_URL + "/" + projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        // web 不传 projectId 正常分页（行为不变）
        mvc.perform(get(PROJECT_PAGE_URL))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get(PROJECT_PAGE_URL).param("projectId", projectId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
    }

    // ==================== V32：API Key 冷启动 my-projects（最小只读） ====================

    @Test
    void myProjects_apiKeyWithModuleAccessOnly_returnsVisibleProjects200() throws Exception {
        // 与 Web 登录态同口径：入口仅要求 pm:module:access，数据范围由 PmProjectScopeProvider 过滤（仅成员项目）
        mockMvc.perform(get("/api/pm/project/my-projects"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value(projectId.toString()))
                .andExpect(jsonPath("$.data[0].key").value("PROJ"))
                .andExpect(jsonPath("$.data[0].name").value("项目"))
                .andExpect(jsonPath("$.data[0].description").doesNotExist());
    }

    @Test
    void myProjects_apiKeyWithoutModuleAccess_403() throws Exception {
        MockMvc mvc = withKeyCodes(Set.of(PmPermissionCodes.PROJECT_READ));
        mvc.perform(get("/api/pm/project/my-projects"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void myProjects_webSession_returnsVisibleProjects200() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controllers)
                .addInterceptors(webAuth())
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
        mvc.perform(get("/api/pm/project/my-projects"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value(projectId.toString()));
    }
}
