package com.ruanzh.pm.contract;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.controller.PmTaskController;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.PmTaskState;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskCaseService;
import com.ruanzh.pm.service.PmTaskService;
import com.ruanzh.pm.service.PmTaskStandardService;
import com.ruanzh.pm.service.PmTaskStateService;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityLog;
import com.ruanzh.pm.service.biz.PmTaskAttachmentBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.pm.service.biz.PmTaskNotificationPublisher;
import com.ruanzh.pm.service.biz.PmTaskStandardBizService;
import com.ruanzh.pm.service.biz.PmTaskStateBizService;
import com.ruanzh.pm.service.biz.PmTaskViewAssembler;
import com.ruanzh.pm.util.PmTaskNoAllocator;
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
import org.mockito.MockedStatic;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 任务状态推进权限 HTTP 契约（#112）：
 * <ul>
 *     <li>项目角色无 {@code pm:task:edit} 时，任务执行人（{@code assigneeId=当前账户}）可凭 {@code pm:task:verify}
 *         推进自己分派任务的状态（{@code PUT /{taskId}/status} 与 {@code POST /{taskId}/comments-with-status}）；</li>
 *     <li>非执行人即使持有 {@code pm:task:verify}（含创建者）也不可推进他人任务状态 → HTTP 403；</li>
 *     <li>API Key 还须同时在 {@code allowedPermissionCodes} 内包含对应权限码（超管通配不穿透）；</li>
 *     <li>状态流转回退只放开状态字段，{@code PUT /api/pm/task/{id}} 仍要求 {@code pm:task:edit} → HTTP 403；</li>
 *     <li>既有 {@code pm:task:edit} 口径不回归。</li>
 * </ul>
 */
class PmTaskStatusPermissionContractTest {

    private final UUID accountId = UUID.randomUUID();
    private final UUID otherAccountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();
    private final UUID permissionId = UUID.randomUUID();

    private final Set<String> verifyOnly = Set.of(PmPermissionCodes.TASK_VERIFY);
    private Set<String> projectRoleCodes;
    private UUID taskAssigneeId;
    private UUID taskReporterId;
    private PmTaskBizService taskBizService;
    private Object[] controllers;

    @BeforeEach
    void setUp() {
        projectRoleCodes = verifyOnly;
        taskAssigneeId = accountId;
        taskReporterId = otherAccountId;

        PmTaskMapper pmTaskMapper = mock(PmTaskMapper.class);
        PmProjectMapper pmProjectMapper = mock(PmProjectMapper.class);
        PmProjectMemberMapper memberMapper = mock(PmProjectMemberMapper.class);
        SysRoleMapper sysRoleMapper = mock(SysRoleMapper.class);
        SysRolePermissionMapper sysRolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysPermissionMapper sysPermissionMapper = mock(SysPermissionMapper.class);
        ProjectPermissionService permissionService = new ProjectPermissionService(
                pmProjectMapper, memberMapper, sysRoleMapper, sysRolePermissionMapper,
                sysPermissionMapper, new ConcurrentMapCacheManager(ProjectPermissionService.PERMISSION_CACHE_NAME));

        when(memberMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            PmProjectMember member = new PmProjectMember();
            member.setProjectId(projectId);
            member.setAccountId(accountId);
            member.setRoleId(roleId);
            return member;
        });
        PmProject project = new PmProject();
        project.setId(projectId);
        project.setKey("PROJ");
        project.setName("项目");
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project);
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
        when(sysPermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            List<SysPermission> permissions = new ArrayList<>();
            for (String code : projectRoleCodes) {
                SysPermission permission = new SysPermission();
                permission.setId(permissionId);
                permission.setPermissionCode(code);
                permission.setStatus(1);
                permissions.add(permission);
            }
            return permissions;
        });

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            PmTask task = new PmTask();
            task.setId(taskId);
            task.setProjectId(projectId);
            task.setNum(1);
            task.setType("task");
            task.setTitle("任务");
            task.setStatus("backlog");
            task.setAssigneeId(taskAssigneeId);
            task.setReporterId(taskReporterId);
            task.setVersion(1L);
            return task;
        });

        PmTaskState backlog = new PmTaskState();
        backlog.setId(UUID.randomUUID());
        backlog.setCode("backlog");
        backlog.setName("待规划");
        backlog.setColor("#fff");
        backlog.setCategory("todo");
        backlog.setSortOrder(1);
        PmTaskState done = new PmTaskState();
        done.setId(UUID.randomUUID());
        done.setCode("done");
        done.setName("已完成");
        done.setColor("#fff");
        done.setCategory("done");
        done.setSortOrder(2);
        PmTaskStateMapper stateMapper = mock(PmTaskStateMapper.class);
        when(stateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(backlog, done));
        PmTaskStateBizService stateBizService = new PmTaskStateBizService(
                mock(PmTaskStateService.class), stateMapper, permissionService);

        PmTaskViewAssembler assembler = mock(PmTaskViewAssembler.class);
        when(assembler.assembleDetail(any(), any()))
                .thenReturn(new PmTaskDetailVO(null, List.of(), null, null));
        PmTaskActivityLog activityLog = mock(PmTaskActivityLog.class);
        when(activityLog.append(any(), any(), any(), any(), any(), any(), any())).thenAnswer(inv -> {
            PmTaskActivity activity = new PmTaskActivity();
            activity.setId(UUID.randomUUID());
            activity.setProjectId(projectId);
            activity.setTaskId(taskId);
            return activity;
        });

        taskBizService = new PmTaskBizService(
                mock(PmTaskService.class), pmTaskMapper, mock(PmTaskStandardService.class),
                mock(PmTaskCaseService.class), mock(PmTaskStandardMapper.class), pmProjectMapper,
                mock(PmPlanMapper.class), memberMapper, mock(PmTaskNoAllocator.class),
                stateBizService, mock(PmTaskStandardBizService.class), mock(PmTaskActivityBizService.class),
                mock(PmTaskAttachmentBizService.class), activityLog, assembler, permissionService,
                mock(PmTaskNotificationPublisher.class),
                mock(com.ruanzh.pm.service.biz.PmAccountNameResolver.class));
        controllers = new Object[]{
                new PmTaskController(taskBizService, mock(PmTaskActivityBizService.class))
        };
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private MockMvc mvc(boolean apiKey, Set<String> allowedCodes) {
        HandlerInterceptor auth = new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                LoginAccount account = new LoginAccount();
                account.setId(accountId);
                account.setSuperAdmin(false);
                account.setPermissions(Set.of(PmPermissionCodes.MODULE_ACCESS));
                LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
                if (apiKey) {
                    request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
                    request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                            new ApiKeyIdentity(UUID.randomUUID(), "pk_status_contract", accountId, account,
                                    allowedCodes));
                }
                ServletRequestAttributes current =
                        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (current == null || !current.getRequest().equals(request)) {
                    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
                }
                return new RequirePermissionInterceptor().preHandle(request, response, handler);
            }
        };
        return MockMvcBuilders.standaloneSetup(controllers)
                .addInterceptors(auth)
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
    }

    private static UpdateChain<PmTask> mockUpdateChain() {
        @SuppressWarnings("unchecked")
        UpdateChain<PmTask> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(true);
        return chain;
    }

    private static final String STATUS_BODY = "{\"status\":\"done\",\"version\":1}";
    private static final String COMMENT_STATUS_BODY =
            "{\"note\":\"已修复并自测\",\"status\":\"done\",\"version\":1}";
    private static final String EDIT_BODY =
            "{\"version\":1,\"title\":\"越权改标题\",\"type\":\"task\"}";

    @Test
    void apiKeyVerifyOnlyAssignee_canAdvanceOwnStatus200() throws Exception {
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_VERIFY));
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            UpdateChain<PmTask> chain = mockUpdateChain();
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            mvc.perform(put("/api/pm/task/{id}/status", taskId)
                            .contentType(MediaType.APPLICATION_JSON).content(STATUS_BODY))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        }
    }

    @Test
    void apiKeyVerifyOnlyNonAssignee_cannotChangeStatus403() throws Exception {
        taskAssigneeId = otherAccountId;
        taskReporterId = accountId;
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_VERIFY));
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            UpdateChain<PmTask> chain = mockUpdateChain();
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            mvc.perform(put("/api/pm/task/{id}/status", taskId)
                            .contentType(MediaType.APPLICATION_JSON).content(STATUS_BODY))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        }
    }

    @Test
    void apiKeyVerifyOnlyAssignee_canCommentWithStatus200() throws Exception {
        projectRoleCodes = Set.of(PmPermissionCodes.TASK_COMMENT, PmPermissionCodes.TASK_VERIFY);
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS,
                PmPermissionCodes.TASK_COMMENT, PmPermissionCodes.TASK_VERIFY));
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            UpdateChain<PmTask> chain = mockUpdateChain();
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            mvc.perform(post("/api/pm/task/{id}/comments-with-status", taskId)
                            .contentType(MediaType.APPLICATION_JSON).content(COMMENT_STATUS_BODY))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        }
    }

    @Test
    void apiKeyVerifyOnly_cannotEditOtherTaskFields403() throws Exception {
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_VERIFY));
        mvc.perform(put("/api/pm/task/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON).content(EDIT_BODY))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void apiKeyWithoutAllowedVerifyCode_403() throws Exception {
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_COMMENT));
        mvc.perform(put("/api/pm/task/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON).content(STATUS_BODY))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void webVerifyOnlyAssignee_canAdvanceOwnStatus200_nonAssignee403() throws Exception {
        MockMvc mvc = mvc(false, Set.of());
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            UpdateChain<PmTask> chain = mockUpdateChain();
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            mvc.perform(put("/api/pm/task/{id}/status", taskId)
                            .contentType(MediaType.APPLICATION_JSON).content(STATUS_BODY))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        }
        taskAssigneeId = otherAccountId;
        taskReporterId = accountId;
        mvc.perform(put("/api/pm/task/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON).content(STATUS_BODY))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void webEditPermission_keepsExistingBehavior200() throws Exception {
        projectRoleCodes = Set.of(PmPermissionCodes.TASK_EDIT);
        MockMvc mvc = mvc(false, Set.of());
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            UpdateChain<PmTask> chain = mockUpdateChain();
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            mvc.perform(put("/api/pm/task/{id}/status", taskId)
                            .contentType(MediaType.APPLICATION_JSON).content(STATUS_BODY))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        }
    }
}
