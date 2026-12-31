package com.ruanzh.pm.contract;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.service.FileService;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.controller.PmAttachmentController;
import com.ruanzh.pm.controller.PmMemberController;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberManageMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskAttachmentMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmProjectMemberManage;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskAttachment;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectMemberManageService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.PmTaskAttachmentService;
import com.ruanzh.pm.service.biz.PmProjectMemberBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberManageBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityLog;
import com.ruanzh.pm.service.biz.PmTaskAttachmentBizService;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API Key 写权限缺口 HTTP 契约测试（真实 Controller → 真实 BizService → 真实 ProjectPermissionService，
 * 含 order 95 {@link RequirePermissionInterceptor} 与 {@link GlobalExceptionHandler}）：
 * <ul>
 *     <li>只读 key（{@code pm:module:access} + 7 个读码，无写码）调 {@code POST /api/pm/upload}（含/不含 owner）
 *         → HTTP 403，{@code prepareUpload} / {@code sys_file} insert / {@code pm_task_attachment} save /
 *         活动写入全为 0；</li>
 *     <li>key 含 {@code pm:attachment:upload} 且项目角色具备该码 → 上传 200（sys_file 落库 +1，带 owner 时写关联与活动）；
 *         项目角色无 {@code pm:attachment:upload} 时即使 key 勾了该码仍拒绝且不写文件；</li>
 *     <li>只读 key 对非成员项目调 {@code POST .../join-requests} → HTTP 403，申请记录 0 新增；
 *         含 {@code pm:member:invite} 或 {@code pm:member:update} 的 key 对非成员项目申请 200；
 *         web 会话无写码也能对非成员项目申请（行为不变），已是成员 409；</li>
 *     <li>既有 PM 读接口与 API Key 空 {@code projectId} 拒绝不回归；API Key 调自管端点仍 403。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
class PmApiKeyWritePermissionContractTest {

    private static final Set<String> READ_ONLY_CODES = Set.of(
            PmPermissionCodes.MODULE_ACCESS,
            PmPermissionCodes.TASK_READ, PmPermissionCodes.PROJECT_READ, PmPermissionCodes.PLAN_READ,
            PmPermissionCodes.MEMBER_READ, PmPermissionCodes.ATTACHMENT_READ, PmPermissionCodes.BADCASE_READ,
            PmPermissionCodes.TASK_STATE_READ);

    private final UUID accountId = UUID.randomUUID();
    private final UUID outsiderAccountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();
    private final UUID permissionId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID fileId = UUID.randomUUID();

    private Set<String> projectRoleCodes;
    private SysFileMapper sysFileMapper;
    private FileService fileService;
    private PmTaskAttachmentService attachmentService;
    private PmProjectMemberManageService manageService;
    private PmProjectMemberManageMapper manageMapper;
    private PmProjectMemberMapper memberMapper;
    private PmTaskAttachmentMapper attachmentMapper;
    private PmTaskActivityLog activityLog;
    private PmProjectMemberManageBizService memberManageBizService;
    private Object[] controllers;

    @RestController
    @RequestMapping("/api/user/apikey")
    static class SelfManageEndpointProbe {
        @GetMapping
        public String page() {
            return "ok";
        }

        @GetMapping("/scopes")
        public String scopes() {
            return "ok";
        }

        @PostMapping
        public String create() {
            return "ok";
        }

        @DeleteMapping("/{id}")
        public String revoke(@PathVariable String id) {
            return "ok";
        }

        @PostMapping("/{id}/rotate")
        public String rotate(@PathVariable String id) {
            return "ok";
        }

        @PutMapping("/{id}/scopes")
        public String updateScopes(@PathVariable String id) {
            return "ok";
        }
    }

    @BeforeEach
    void setUp() {
        projectRoleCodes = Set.of(PmPermissionCodes.PROJECT_CODES.toArray(new String[0]));
        PmProjectMapper pmProjectMapper = mock(PmProjectMapper.class);
        memberMapper = mock(PmProjectMemberMapper.class);
        SysRoleMapper sysRoleMapper = mock(SysRoleMapper.class);
        SysRolePermissionMapper sysRolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysPermissionMapper sysPermissionMapper = mock(SysPermissionMapper.class);
        ProjectPermissionService permissionService = new ProjectPermissionService(
                pmProjectMapper, memberMapper, sysRoleMapper, sysRolePermissionMapper,
                sysPermissionMapper, new ConcurrentMapCacheManager(ProjectPermissionService.PERMISSION_CACHE_NAME));

        // 默认当前账户是 projectId 的成员；非成员场景按 accountId 区分返回 null
        when(memberMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            PmProjectMember member = memberForCurrentSnapshot();
            return member;
        });
        PmProject project = new PmProject();
        project.setId(projectId);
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

        sysFileMapper = mock(SysFileMapper.class);
        fileService = mock(FileService.class);
        attachmentService = mock(PmTaskAttachmentService.class);
        attachmentMapper = mock(PmTaskAttachmentMapper.class);
        activityLog = mock(PmTaskActivityLog.class);
        PmTaskMapper taskMapper = mock(PmTaskMapper.class);
        PmTask task = new PmTask();
        task.setId(taskId);
        task.setProjectId(projectId);
        when(taskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task);
        when(fileService.prepareUpload(any(), any(), any())).thenAnswer(inv -> {
            SysFileConfig config = new SysFileConfig();
            config.setId(UUID.randomUUID());
            config.setStorageType("local");
            MultipartFile file = inv.getArgument(0);
            return new PendingUpload(file.getOriginalFilename(), "/pm/" + file.getOriginalFilename(),
                    "text/plain", file.getSize(), "md5-contract", "txt", config, "/pm/" + file.getOriginalFilename(),
                    null, true);
        });
        when(sysFileMapper.insert(any(SysFile.class))).thenAnswer(inv -> {
            SysFile file = inv.getArgument(0);
            file.setId(fileId);
            return 1;
        });
        when(sysFileMapper.selectOneById(fileId)).thenAnswer(inv -> {
            SysFile file = new SysFile();
            file.setId(fileId);
            file.setFileName("probe.txt");
            return file;
        });
        when(attachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(attachmentService.save(any(PmTaskAttachment.class))).thenAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(UUID.randomUUID());
            return true;
        });
        PmTaskAttachmentBizService attachmentBizService = new PmTaskAttachmentBizService(
                attachmentService, attachmentMapper, taskMapper, mock(PmTaskStandardMapper.class),
                fileService, sysFileMapper, permissionService, activityLog, List.of());

        manageMapper = mock(PmProjectMemberManageMapper.class);
        manageService = mock(PmProjectMemberManageService.class);
        when(manageMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> null);
        when(manageService.save(any(PmProjectMemberManage.class))).thenAnswer(inv -> {
            ((PmProjectMemberManage) inv.getArgument(0)).setId(UUID.randomUUID());
            return true;
        });
        PmProjectMemberManageBizService memberManage = new PmProjectMemberManageBizService(
                manageService, manageMapper, mock(PmProjectMemberService.class), memberMapper, pmProjectMapper,
                sysRoleMapper, mock(com.ruanzh.pm.service.biz.PmAccountNameResolver.class), permissionService,
                mock(PmProjectMemberBizService.class), null, mock(com.ruanzh.sys.dao.SysAccountMapper.class));
        memberManageBizService = memberManage;

        controllers = new Object[]{
                new PmAttachmentController(attachmentBizService),
                new PmMemberController(mock(PmProjectMemberBizService.class), memberManage),
                new SelfManageEndpointProbe()
        };
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private PmProjectMember memberForCurrentSnapshot() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot == null || snapshot.loginAccount() == null
                || outsiderAccountId.equals(snapshot.loginAccount().getId())) {
            return null;
        }
        PmProjectMember member = new PmProjectMember();
        member.setAccountId(snapshot.loginAccount().getId());
        member.setProjectId(projectId);
        member.setRoleId(roleId);
        return member;
    }

    private MockMvc mvc(boolean apiKey, Set<String> allowedCodes, UUID accountId, String... accountPermissions)
            throws Exception {
        HandlerInterceptor auth = new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                LoginAccount account = new LoginAccount();
                account.setId(accountId);
                account.setSuperAdmin(false);
                account.setPermissions(Set.of(accountPermissions.length == 0
                        ? new String[]{PmPermissionCodes.MODULE_ACCESS} : accountPermissions));
                LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
                if (apiKey) {
                    request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
                    request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                            new ApiKeyIdentity(UUID.randomUUID(), "pk_write_contract", accountId, account, allowedCodes));
                }
                ServletRequestAttributes current = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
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

    private static MockMultipartFile probeFile() {
        return new MockMultipartFile("file", "probe.txt", "text/plain", "item107-probe".getBytes());
    }

    // ==================== POST /api/pm/upload ====================

    @Test
    void readOnlyKey_upload403_andNoSysFileAttachmentOrActivityWritten() throws Exception {
        MockMvc mvc = mvc(true, READ_ONLY_CODES, accountId);
        mvc.perform(multipart("/api/pm/upload").file(probeFile()).param("projectId", projectId.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(multipart("/api/pm/upload").file(probeFile())
                        .param("projectId", projectId.toString())
                        .param("ownerType", PmStatus.OWNER_TASK).param("ownerId", taskId.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));

        verify(fileService, never()).prepareUpload(any(), any(), any());
        verify(sysFileMapper, never()).insert(any(SysFile.class));
        verify(attachmentService, never()).save(any(PmTaskAttachment.class));
        verify(activityLog, never()).append(any(), any(), any(), any(), any(), any(), any());
        verify(fileService, never()).incrementRef(any());
    }

    @Test
    void uploadPermissionKey_allowsFileOnlyAndOwnerUpload_butRejectsNullProjectId() throws Exception {
        Set<String> codes = Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.ATTACHMENT_UPLOAD);
        MockMvc mvc = mvc(true, codes, accountId);

        mvc.perform(multipart("/api/pm/upload").file(probeFile()).param("projectId", projectId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.fileId").value(fileId.toString()))
                .andExpect(jsonPath("$.data.attachmentId").doesNotExist());
        verify(sysFileMapper, times(1)).insert(any(SysFile.class));
        verify(attachmentService, never()).save(any(PmTaskAttachment.class));

        mvc.perform(multipart("/api/pm/upload").file(probeFile())
                        .param("projectId", projectId.toString())
                        .param("ownerType", PmStatus.OWNER_TASK).param("ownerId", taskId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.attachmentId").isNotEmpty());
        verify(sysFileMapper, times(2)).insert(any(SysFile.class));
        verify(attachmentService, times(1)).save(any(PmTaskAttachment.class));
        verify(fileService, times(1)).incrementRef(fileId);

        // projectId 必填约束不回归（@RequestParam 缺失 → 400）
        mvc.perform(multipart("/api/pm/upload").file(probeFile()))
                .andExpect(status().isBadRequest());
        verify(sysFileMapper, times(2)).insert(any(SysFile.class));
    }

    @Test
    void uploadPermissionKey_butProjectRoleLacksUploadCode_rejectedWithoutFileWrite() throws Exception {
        projectRoleCodes = Set.of(PmPermissionCodes.TASK_READ, PmPermissionCodes.ATTACHMENT_READ);
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.ATTACHMENT_UPLOAD), accountId);
        mvc.perform(multipart("/api/pm/upload").file(probeFile()).param("projectId", projectId.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        verify(fileService, never()).prepareUpload(any(), any(), any());
        verify(sysFileMapper, never()).insert(any(SysFile.class));
    }

    @Test
    void uploadPermissionKey_butNonMemberOfTargetProject_returns404WithoutFileWrite() throws Exception {
        MockMvc mvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.ATTACHMENT_UPLOAD),
                outsiderAccountId);
        mvc.perform(multipart("/api/pm/upload").file(probeFile()).param("projectId", projectId.toString()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
        mvc.perform(multipart("/api/pm/upload").file(probeFile())
                        .param("projectId", projectId.toString())
                        .param("ownerType", PmStatus.OWNER_TASK).param("ownerId", taskId.toString()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
        verify(fileService, never()).prepareUpload(any(), any(), any());
        verify(sysFileMapper, never()).insert(any(SysFile.class));
        verify(attachmentService, never()).save(any(PmTaskAttachment.class));
        verify(activityLog, never()).append(any(), any(), any(), any(), any(), any(), any());
    }

    // ==================== POST /api/pm/project/{projectId}/join-requests ====================

    @Test
    void readOnlyKey_applyJoinForNonMember403_andZeroRowsWritten() throws Exception {
        MockMvc mvc = mvc(true, READ_ONLY_CODES, outsiderAccountId);
        mvc.perform(post("/api/pm/project/" + projectId + "/join-requests")
                        .contentType("application/json").content("{\"message\":\"apply\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        mvc.perform(post("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isForbidden());
        verify(manageService, never()).save(any(PmProjectMemberManage.class));
    }

    @Test
    void memberWriteCodeKey_applyJoinForNonMember200() throws Exception {
        MockMvc inviteMvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.MEMBER_INVITE),
                outsiderAccountId);
        inviteMvc.perform(post("/api/pm/project/" + projectId + "/join-requests")
                        .contentType("application/json").content("{\"message\":\"with invite\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.type").value(PmStatus.JOIN_TYPE_APPLY));
        verify(manageService, times(1)).save(any(PmProjectMemberManage.class));

        MockMvc updateMvc = mvc(true, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.MEMBER_UPDATE),
                outsiderAccountId);
        updateMvc.perform(post("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(manageService, times(2)).save(any(PmProjectMemberManage.class));
    }

    @Test
    void webSession_nonMemberApplyWithoutWriteCodeStillAllowed_alreadyMember409() throws Exception {
        final PmProjectMemberManage[] savedHolder = new PmProjectMemberManage[1];
        when(manageMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenAnswer(inv -> savedHolder[0]);
        when(manageService.save(any(PmProjectMemberManage.class))).thenAnswer(inv -> {
            PmProjectMemberManage row = inv.getArgument(0);
            row.setId(UUID.randomUUID());
            savedHolder[0] = row;
            return true;
        });
        MockMvc outsiderMvc = mvc(false, Set.of(), outsiderAccountId, PmPermissionCodes.MODULE_ACCESS);
        outsiderMvc.perform(post("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(manageService, times(1)).save(any(PmProjectMemberManage.class));

        MockMvc memberMvc = mvc(false, Set.of(), accountId, PmPermissionCodes.MODULE_ACCESS);
        memberMvc.perform(post("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(409));
    }

    // ==================== 既有读/空 projectId/自管端点不回归 ====================

    @Test
    void readOnlyKey_existingMemberReadWithProjectId200_withoutProjectIdMembersNotApplicable_selfManage403() throws Exception {
        MockMvc mvc = mvc(true, READ_ONLY_CODES, accountId);
        mvc.perform(get("/api/pm/project/" + projectId + "/members"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/pm/project/" + projectId + "/join-requests"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));

        mvc.perform(get("/api/user/apikey/scopes")).andExpect(status().isForbidden());
        mvc.perform(get("/api/user/apikey")).andExpect(status().isForbidden());
        mvc.perform(post("/api/user/apikey")).andExpect(status().isForbidden());
        mvc.perform(put("/api/user/apikey/" + UUID.randomUUID() + "/scopes")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/user/apikey/" + UUID.randomUUID())).andExpect(status().isForbidden());
    }
}
