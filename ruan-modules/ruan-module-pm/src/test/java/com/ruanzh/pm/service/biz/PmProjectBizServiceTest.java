package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.apikey.ApiKeyAuthException;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmTaskState;
import com.ruanzh.pm.entity.dto.DeletePmProjectReq;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmProjectQueryDto;
import com.ruanzh.pm.entity.dto.PmProjectUpdateDto;
import com.ruanzh.pm.entity.vo.PmProjectBriefVO;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.PmProjectService;
import com.ruanzh.pm.service.PmTaskStateService;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
 * {@link PmProjectBizService} 单测（Mockito，不连 DB）：
 * 覆盖 §6.1 五个端点：创建事务（pm_project + owner 成员 + 复制状态模板）/ 我的项目列表（分页）/
 * 详情 / 修改设置（pm:project:update 或 pm:project:manage；version 命中 0 行 → 409）/ 删除（仅 owner；
 * version 命中 0 行 → 409；afterCommit 失效项目权限缓存）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmProjectBizServiceTest {

    @Mock
    private PmProjectService pmProjectService;
    @Mock
    private PmProjectMapper pmProjectMapper;
    @Mock
    private PmProjectMemberService pmProjectMemberService;
    @Mock
    private PmTaskStateService pmTaskStateService;
    @Mock
    private PmTaskStateMapper pmTaskStateMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private ProjectPermissionService projectPermissionService;
    @Mock
    private PmProjectMemberMapper pmProjectMemberMapper;
    @Mock
    private PmTaskMapper pmTaskMapper;

    private PmProjectBizService service;

    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmProjectBizService(pmProjectService, pmProjectMapper, pmProjectMemberService,
                pmTaskStateService, pmTaskStateMapper, sysRoleMapper, projectPermissionService,
                pmProjectMemberMapper, pmTaskMapper);
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        // 权限服务是 mock：currentAccountOrNull 返回当前登录账户快照（真实实现读 LoginAccountContext）
        when(projectPermissionService.currentAccountOrNull()).thenReturn(account);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private static PmProject project(UUID id, String key) {
        PmProject p = new PmProject();
        p.setId(id);
        p.setKey(key);
        p.setName("项目" + key);
        p.setDescription("desc");
        p.setRepoUrl("https://git.example.com/repo");
        p.setBaseBranch("master");
        p.setNumSeq(0);
        p.setVersion(0L);
        return p;
    }

    private static SysRole ownerRole() {
        SysRole role = new SysRole();
        role.setId(UUID.randomUUID());
        role.setRoleCode(PmPermissionCodes.ROLE_PROJECT_OWNER);
        role.setScope(PermissionConstants.RoleScope.PROJECT);
        role.setStatus(1);
        return role;
    }

    private static List<PmTaskState> templates() {
        List<PmTaskState> list = new ArrayList<>();
        String[] codes = {"backlog", "todo", "done"};
        for (int i = 0; i < codes.length; i++) {
            PmTaskState t = new PmTaskState();
            t.setId(UUID.randomUUID());
            t.setCode(codes[i]);
            t.setName("名" + codes[i]);
            t.setColor("#fff");
            t.setCategory(i == 2 ? "done" : "todo");
            t.setSortOrder(i + 1);
            list.add(t);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmProject> chainMock(boolean updated) {
        UpdateChain<PmProject> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    private static String render(QueryCondition condition) {
        return condition.toSql(List.of(new com.mybatisflex.core.query.QueryTable("pm_project")),
                new RuanDataPermissionDialect());
    }

    // ==================== POST /api/pm/project（创建） ====================

    @Test
    void create_writesProject_ownerMember_andCopiesStateTemplates_inSameFlow() {
        PmProject saved = project(projectId, "PROJ");
        PmProject reloaded = project(projectId, "PROJ");
        reloaded.setId(projectId);
        SysRole owner = ownerRole();

        // 第一次 selectOneByQuery 是跨项目 KEY 唯一性探测（无重复）；第二次是创建后回读
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null, reloaded);
        doAnswer(inv -> {
            PmProject p = inv.getArgument(0);
            p.setId(projectId);
            return true;
        }).when(pmProjectService).save(any(PmProject.class));
        when(sysRoleMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(owner);
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(templates());
        when(pmTaskStateService.saveBatch(any())).thenReturn(true);
        when(pmProjectMemberService.save(any(PmProjectMember.class))).thenReturn(true);

        PmProjectVO vo = service.create(new PmProjectCreateDto("PROJ", "项目PROJ", "desc",
                "https://git.example.com/repo", "master"));

        assertEquals(projectId, vo.id());
        assertEquals("PROJ", vo.key());
        assertEquals("项目PROJ", vo.name());

        // 1) pm_project：key/name/description/repoUrl/baseBranch + numSeq=0
        ArgumentCaptor<PmProject> projectCaptor = ArgumentCaptor.forClass(PmProject.class);
        verify(pmProjectService).save(projectCaptor.capture());
        PmProject inserted = projectCaptor.getValue();
        assertEquals("PROJ", inserted.getKey());
        assertEquals("项目PROJ", inserted.getName());
        assertEquals("desc", inserted.getDescription());
        assertEquals("https://git.example.com/repo", inserted.getRepoUrl());
        assertEquals("master", inserted.getBaseBranch());
        assertEquals(0, inserted.getNumSeq(), "num_seq 事务计数器初始 0");

        // 2) owner 成员：projectId + accountId=当前登录账户 + roleId=project_owner 角色 + joinedAt
        ArgumentCaptor<PmProjectMember> memberCaptor = ArgumentCaptor.forClass(PmProjectMember.class);
        verify(pmProjectMemberService).save(memberCaptor.capture());
        PmProjectMember ownerMember = memberCaptor.getValue();
        assertEquals(projectId, ownerMember.getProjectId());
        assertEquals(accountId, ownerMember.getAccountId(), "创建者自动成为 owner（当前登录账户）");
        assertEquals(owner.getId(), ownerMember.getRoleId(), "role_id 必须是 scope=project 的 project_owner 角色");
        assertNotNull(ownerMember.getJoinedAt(), "joined_at 必填");

        // 3) 复制全局状态模板为项目覆盖行（project_id=新项目）
        ArgumentCaptor<List<PmTaskState>> statesCaptor = ArgumentCaptor.forClass(List.class);
        verify(pmTaskStateService).saveBatch(statesCaptor.capture());
        List<PmTaskState> copies = statesCaptor.getValue();
        assertEquals(3, copies.size(), "复制全部全局模板（11 个预设态）为项目覆盖行");
        for (PmTaskState copy : copies) {
            assertEquals(projectId, copy.getProjectId(), "覆盖行 project_id = 新项目");
            assertEquals(null, copy.getId(), "新行 id 由 uuidV7 生成器生成（不复制模板 id）");
        }
        assertEquals("backlog", copies.get(0).getCode());
        assertEquals("todo", copies.get(1).getCode());
        assertEquals("done", copies.get(2).getCode());
        assertEquals(3, copies.get(2).getSortOrder());
        assertEquals("done", copies.get(2).getCategory());
    }

    @Test
    void create_duplicateKey_409() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(UUID.randomUUID(), "PROJ"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(new PmProjectCreateDto("PROJ", "n", null, null, null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("项目KEY已存在"), ex.getMessage());
        verify(pmProjectService, never()).save(any(PmProject.class));
    }

    @Test
    void create_missingOwnerRole_failsClosed500() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmProject) inv.getArgument(0)).setId(projectId);
            return true;
        }).when(pmProjectService).save(any(PmProject.class));
        when(sysRoleMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(new PmProjectCreateDto("PROJ", "n", null, null, null)));
        assertEquals(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), ex.getCode());
        verify(pmProjectMemberService, never()).save(any(PmProjectMember.class));
    }

    @Test
    void create_requiresLoginSnapshot_401() {
        when(projectPermissionService.currentAccountOrNull()).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(new PmProjectCreateDto("PROJ", "n", null, null, null)));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    void create_noTemplatesStillCreatesProject_withoutStateCopy() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null, project(projectId, "PROJ"));
        doAnswer(inv -> {
            ((PmProject) inv.getArgument(0)).setId(projectId);
            return true;
        }).when(pmProjectService).save(any(PmProject.class));
        when(sysRoleMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(ownerRole());
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());

        PmProjectVO vo = service.create(new PmProjectCreateDto("PROJ", "n", null, null, null));
        assertEquals("PROJ", vo.key());
        verify(pmTaskStateService, never()).saveBatch(any());
    }

    // ==================== GET /api/pm/project（我的项目列表） ====================

    @Test
    @SuppressWarnings("unchecked")
    void page_filtersByKeyword_andPaginatesThroughProjectScope() {
        Page<PmProject> dbPage = new Page<>(2, 20, 41);
        dbPage.setRecords(List.of(project(projectId, "PROJ")));
        when(pmProjectService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);

        Page<PmProjectVO> result = service.page(new PmProjectQueryDto("pro", 2, 20, null));

        verify(projectPermissionService).requireApiKeyProjectRead(null, PmPermissionCodes.PROJECT_READ);
        assertEquals(2, result.getPageNumber());
        assertEquals(20, result.getPageSize());
        assertEquals(41, result.getTotalRow());
        assertEquals(1, result.getRecords().size());
        assertEquals("PROJ", result.getRecords().get(0).key());

        ArgumentCaptor<Page> pageCaptor = ArgumentCaptor.forClass(Page.class);
        ArgumentCaptor<QueryWrapper> wrapperCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmProjectService).page(pageCaptor.capture(), wrapperCaptor.capture());
        assertEquals(2, pageCaptor.getValue().getPageNumber());
        assertEquals(20, pageCaptor.getValue().getPageSize());
        String sql = wrapperCaptor.getValue().toSQL();
        assertTrue(sql.contains("`name` LIKE '%pro%'") && sql.contains("`key` LIKE '%pro%'"),
                "keyword 模糊匹配 name/key: " + sql);
        assertTrue(sql.contains(" OR "), "keyword 命中 name OR key: " + sql);
        assertTrue(sql.contains("ORDER BY"), "默认排序已设置: " + sql);
        assertTrue(sql.contains("`updated` DESC"), "按 updated 倒序: " + sql);
    }

    @Test
    void page_aggregatesMemberCountAndTaskCount_perProject() {
        UUID otherProjectId = UUID.randomUUID();
        Page<PmProject> dbPage = new Page<>(1, 10, 2);
        dbPage.setRecords(List.of(project(projectId, "PROJ"), project(otherProjectId, "OTHER")));
        when(pmProjectService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        List<PmProjectMember> members = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            PmProjectMember member = new PmProjectMember();
            member.setProjectId(projectId);
            members.add(member);
        }
        PmProjectMember otherMember = new PmProjectMember();
        otherMember.setProjectId(otherProjectId);
        members.add(otherMember);
        when(pmProjectMemberMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(members);
        List<PmTask> tasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            PmTask task = new PmTask();
            task.setProjectId(projectId);
            tasks.add(task);
        }
        when(pmTaskMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(tasks);

        Page<PmProjectVO> result = service.page(null);

        assertEquals(3, result.getRecords().get(0).memberCount(), "成员数按项目聚合");
        assertEquals(5, result.getRecords().get(0).taskCount(), "任务数按项目聚合");
        assertEquals(1, result.getRecords().get(1).memberCount());
        assertEquals(0, result.getRecords().get(1).taskCount());
    }

    @Test
    void page_nullQueryUsesDefaults() {
        Page<PmProject> dbPage = new Page<>(1, 10, 0);
        dbPage.setRecords(List.of());
        when(pmProjectService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        Page<PmProjectVO> result = service.page(null);
        assertEquals(1, result.getPageNumber());
        assertEquals(10, result.getPageSize());
        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void page_withProjectId_filtersByProjectIdAndChecksApiKeyRead() {
        Page<PmProject> dbPage = new Page<>(1, 10, 1);
        dbPage.setRecords(List.of(project(projectId, "PROJ")));
        when(pmProjectService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(project(projectId, "PROJ"));

        Page<PmProjectVO> result = service.page(new PmProjectQueryDto(null, null, null, projectId));

        assertEquals(1, result.getRecords().size());
        verify(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.PROJECT_READ);
        ArgumentCaptor<QueryWrapper> wrapperCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmProjectService).page(any(Page.class), wrapperCaptor.capture());
        assertTrue(wrapperCaptor.getValue().toSQL().contains("`id` ="), "按 projectId 过滤: " + wrapperCaptor.getValue().toSQL());
    }

    @Test
    void page_apiKeyReadGuardDenied_stopsBeforeQuery() {
        doThrow(ApiKeyAuthException.forbidden("API Key 读取必须指定 projectId"))
                .when(projectPermissionService).requireApiKeyProjectRead(null, PmPermissionCodes.PROJECT_READ);
        assertThrows(ApiKeyAuthException.class, () -> service.page(null));
        verify(pmProjectService, never()).page(any(Page.class), any(QueryWrapper.class));
    }

    // ==================== GET /api/pm/project/my-projects（最小只读） ====================

    @Test
    void listMyProjects_returnsMinimalBriefList_inUpdatedDescOrder() {
        UUID secondProjectId = UUID.randomUUID();
        PmProject first = project(projectId, "PROJ");
        PmProject second = project(secondProjectId, "SEC");
        second.setName("项目SEC");
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(first, second));

        List<PmProjectBriefVO> result = service.listMyProjects();

        assertEquals(2, result.size());
        assertEquals(projectId, result.get(0).id());
        assertEquals("PROJ", result.get(0).key());
        assertEquals("项目PROJ", result.get(0).name());
        assertEquals("https://git.example.com/repo", result.get(0).repoUrl());
        assertEquals("master", result.get(0).baseBranch());
        assertEquals(secondProjectId, result.get(1).id());
        ArgumentCaptor<QueryWrapper> queryCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmProjectMapper).selectListByQuery(queryCaptor.capture());
        String sql = queryCaptor.getValue().toSQL();
        assertTrue(sql.contains("`updated` DESC"), "按 updated 倒序: " + sql);
        assertTrue(sql.contains("`created` DESC"), "按 created 倒序: " + sql);
        assertTrue(sql.contains("`id` DESC"), "按 id 倒序: " + sql);
        verify(projectPermissionService, never()).requireApiKeyProjectRead(any(), anyString());
    }

    @Test
    void listMyProjects_empty_returnsEmptyList() {
        when(pmProjectMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        assertTrue(service.listMyProjects().isEmpty());
    }

    @Test
    void listMyProjects_withoutLoginSnapshot_401() {
        when(projectPermissionService.currentAccountOrNull()).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.listMyProjects());
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    // ==================== GET /api/pm/project/{id}（详情） ====================

    @Test
    void detail_returnsVisibleProject_fromPermissionService() {
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(project(projectId, "PROJ"));
        PmProjectVO vo = service.detail(projectId);
        assertEquals(projectId, vo.id());
        assertEquals("PROJ", vo.key());
        assertEquals("desc", vo.description());
        verify(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.PROJECT_READ);
    }

    // ==================== PUT /api/pm/project/{id}（改项目设置） ====================

    @Test
    void update_conditionalVersionUpdate_success_andRendersVersionAndDeletedConditions() {
        PmProject existing = project(projectId, "PROJ");
        PmProject fresh = project(projectId, "PROJ");
        fresh.setName("新名");
        fresh.setVersion(1L);
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing, fresh);
        UpdateChain<PmProject> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(chain);
            PmProjectVO vo = service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "新名", "d2",
                    "https://git.example.com/new", "main"));

            assertEquals("新名", vo.name());
            assertEquals("新名", fresh.getName());
            assertEquals("PROJ", fresh.getKey());
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PROJECT_UPDATE);
        verify(chain).set(PM_PROJECT.KEY, "PROJ");
        verify(chain).set(PM_PROJECT.NAME, "新名");
        verify(chain).set(PM_PROJECT.DESCRIPTION, "d2");
        verify(chain).set(PM_PROJECT.REPO_URL, "https://git.example.com/new");
        verify(chain).set(PM_PROJECT.BASE_BRANCH, "main");
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        QueryCondition all = whereCaptor.getValue();
        for (QueryCondition c : andCaptor.getAllValues()) {
            all = all.and(c);
        }
        String rendered = render(all);
        assertTrue(rendered.contains("`version` = ?"), "条件更新必须带 version 乐观锁: " + rendered);
        assertTrue(rendered.contains("`deleted` = ?"), "条件更新必须带 deleted=0（UpdateChain 不自动加逻辑删条件）: " + rendered);
        assertTrue(rendered.contains("`id` = ?"), "按主键更新: " + rendered);
        verify(chain).update();
    }

    @Test
    void update_zeroRowsAffected_throws409Conflict() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(projectId, "PROJ"));
        UpdateChain<PmProject> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "n", null, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
    }

    @Test
    void update_permissionDenied_propagates403() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:project:update"))
                .when(projectPermissionService).require(eq(projectId), anyString());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "n", null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(pmProjectMapper, never()).selectOneByQuery(any(QueryWrapper.class));
    }

    @Test
    void update_nonMember_propagates404() {
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员"))
                .when(projectPermissionService).require(eq(projectId), anyString());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "n", null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void update_projectManageHolder_bypassesProjectRoleCheck_butProjectMustBeVisible() {
        when(projectPermissionService.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE)).thenReturn(true);
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(project(projectId, "PROJ"));
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project(projectId, "PROJ"));
        UpdateChain<PmProject> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(chain);
            service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "m", null, null, null));
        }
        verify(projectPermissionService).requireVisibleProject(projectId);
        verify(projectPermissionService, never()).require(any(), anyString());
    }

    @Test
    void update_manageHolderProjectInvisible_404() {
        when(projectPermissionService.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE)).thenReturn(true);
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "m", null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void update_keyChanged_duplicateConflict409() {
        PmProject existing = project(projectId, "OLD");
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(existing, project(UUID.randomUUID(), "NEW"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(projectId, new PmProjectUpdateDto(0L, "NEW", "n", null, null, null)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("项目KEY已存在"), ex.getMessage());
    }

    @Test
    void update_projectNotFound_404() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(projectId, new PmProjectUpdateDto(0L, "PROJ", "n", null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    // ==================== DELETE /api/pm/project/{id}（仅 owner） ====================

    @Test
    void delete_onlyOwner_conditionalLogicDelete_evictsProjectPermissionCache() {
        UpdateChain<PmProject> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(chain);
            assertTrue(service.delete(projectId, new DeletePmProjectReq(3L)));
        }
        verify(projectPermissionService).requireProjectOwner(projectId);
        verify(chain).set(PM_PROJECT.DELETED, 1);
        verify(chain).set(eq(PM_PROJECT.DELETE_TIME), any());
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        QueryCondition all = whereCaptor.getValue();
        for (QueryCondition c : andCaptor.getAllValues()) {
            all = all.and(c);
        }
        String rendered = render(all);
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?") && rendered.contains("`id` = ?"),
                "逻辑删条件必须带 version + deleted=0 + id: " + rendered);
        verify(chain).update();
        verify(projectPermissionService).evictByProject(projectId);
    }

    @Test
    void delete_nonOwner403_orNonMember404_propagates() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "仅项目负责人可执行该操作"))
                .when(projectPermissionService).requireProjectOwner(projectId);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.delete(projectId, new DeletePmProjectReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(projectPermissionService, never()).evictByProject(any());
        assertTrue(ex.getMessage().contains("仅项目负责人"), "非 owner（含 admin / pm:project:manage）→ 403");
    }

    @Test
    void delete_zeroRowsAffected_throws409Conflict() {
        UpdateChain<PmProject> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProject.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.delete(projectId, new DeletePmProjectReq(9L)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
        verify(projectPermissionService, never()).evictByProject(any());
    }
}
