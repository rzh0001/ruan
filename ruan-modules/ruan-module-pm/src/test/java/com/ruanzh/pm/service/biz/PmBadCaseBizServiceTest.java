package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmBadCaseMapper;
import com.ruanzh.pm.entity.PmBadCase;
import com.ruanzh.pm.entity.dto.DeletePmBadCaseReq;
import com.ruanzh.pm.entity.dto.PmBadCaseCreateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseQueryDto;
import com.ruanzh.pm.entity.dto.PmBadCaseUpdateDto;
import com.ruanzh.pm.entity.vo.PmBadCaseVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmBadCaseService;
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

import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmBadCaseTableDef.PM_BAD_CASE;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * {@link PmBadCaseBizService} 单测（Mockito，不连 DB）：§6.5 Bad Case 4 个端点：
 * 检索（projectId/source/category/status 筛选；数据权限由 provider 过滤；projectId 不可见 → 404；checklist 筛选）、
 * 新建（pm:badcase:create；source/taskId 必填；status 默认 open；actorType 缺省按认证方式推导）、
 * 修改（pm:badcase:update；version 条件更新；0 行 → 409）、逻辑删（pm:badcase:delete；version 条件；0 行 → 409）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmBadCaseBizServiceTest {

    @Mock
    private PmBadCaseService pmBadCaseService;
    @Mock
    private PmBadCaseMapper pmBadCaseMapper;
    @Mock
    private ProjectPermissionService projectPermissionService;

    private PmBadCaseBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID badCaseId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID currentAccountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmBadCaseBizService(pmBadCaseService, pmBadCaseMapper, projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        LoginAccount account = new LoginAccount();
        account.setId(currentAccountId);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private PmBadCase badCase(long version) {
        PmBadCase bc = new PmBadCase();
        bc.setId(badCaseId);
        bc.setProjectId(projectId);
        bc.setTaskId(taskId);
        bc.setContent("原内容");
        bc.setSource(PmStatus.BADCASE_SOURCE_BACKEND);
        bc.setStatus(PmStatus.BADCASE_STATUS_OPEN);
        bc.setVersion(version);
        return bc;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmBadCase> chainMock(boolean updated) {
        UpdateChain<PmBadCase> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    // ==================== GET /api/pm/bad-case ====================

    @Test
    void search_filtersByProjectSourceCategoryStatus_providerHandlesDataScope() {
        when(pmBadCaseMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(badCase(0L)));

        List<PmBadCaseVO> list = service.search(new PmBadCaseQueryDto(projectId,
                PmStatus.BADCASE_SOURCE_BACKEND, PmStatus.BADCASE_CATEGORY_TEST_GAP, PmStatus.BADCASE_STATUS_CHECKLIST));

        assertEquals(1, list.size());
        assertEquals(badCaseId, list.get(0).id());
        assertEquals(projectId, list.get(0).projectId());
        assertEquals(taskId, list.get(0).taskId());
        verify(projectPermissionService).requireVisibleProject(projectId);
        verify(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.BADCASE_READ);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmBadCaseMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("`project_id` =") && sql.contains("`source` =")
                        && sql.contains("`category` =") && sql.contains("`status` ="),
                "检索条件 projectId/source/category/status 全部生效: " + sql);
        assertTrue(sql.contains("ORDER BY"), "按 created 倒序: " + sql);
        assertTrue(sql.contains("`created` DESC"), "按 created DESC: " + sql);
    }

    @Test
    void search_noFilter_queriesAllVisibleProjects_andChecklistStatusIsJustAnEqualityFilter() {
        when(pmBadCaseMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        service.search(null);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmBadCaseMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(!sql.contains("`project_id` ="), "未传 projectId 时不加项目条件（由数据权限 provider 过滤）: " + sql);
        verify(projectPermissionService, never()).requireVisibleProject(any());

        service.search(new PmBadCaseQueryDto(null, null, null, PmStatus.BADCASE_STATUS_CHECKLIST));
        ArgumentCaptor<QueryWrapper> captor2 = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmBadCaseMapper, times(2)).selectListByQuery(captor2.capture());
        assertTrue(captor2.getAllValues().get(1).toSQL().contains("`status` =")
                        && captor2.getAllValues().get(1).toSQL().contains(PmStatus.BADCASE_STATUS_CHECKLIST),
                "checklist 经验库带入=等值筛选: " + captor2.getAllValues().get(1).toSQL());
    }

    @Test
    void search_projectNotVisible404() {
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.search(
                new PmBadCaseQueryDto(projectId, null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(pmBadCaseMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void search_notLoggedIn401() {
        when(projectPermissionService.requireCurrentAccountId())
                .thenThrow(new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或缺少登录账户快照"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.search(null));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    // ==================== POST /api/pm/bad-case ====================

    @Test
    void create_success_defaultsStatusOpen_actorUser_forWebSession() {
        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmBadCase) inv.getArgument(0)).setId(badCaseId);
            return true;
        }).when(pmBadCaseService).save(any(PmBadCase.class));

        PmBadCaseCreateDto dto = new PmBadCaseCreateDto(projectId, taskId, null, null,
                " 漏了边界  ", "补单测", PmStatus.BADCASE_SOURCE_BACKEND, PmStatus.BADCASE_CATEGORY_TEST_GAP, null, null);
        PmBadCaseVO vo = service.create(dto);

        assertEquals(badCaseId, vo.id());
        assertEquals(projectId, vo.projectId());
        assertEquals(taskId, vo.taskId());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.BADCASE_CREATE);
        ArgumentCaptor<PmBadCase> captor = ArgumentCaptor.forClass(PmBadCase.class);
        verify(pmBadCaseService).save(captor.capture());
        PmBadCase saved = captor.getValue();
        assertEquals(projectId, saved.getProjectId());
        assertEquals(taskId, saved.getTaskId(), "task_id NOT NULL 必填");
        assertEquals("漏了边界", saved.getContent());
        assertEquals("补单测", saved.getLesson());
        assertEquals(PmStatus.BADCASE_SOURCE_BACKEND, saved.getSource(), "source 必填");
        assertEquals(PmStatus.BADCASE_CATEGORY_TEST_GAP, saved.getCategory());
        assertEquals(PmStatus.BADCASE_STATUS_OPEN, saved.getStatus(), "status 默认 open");
        assertEquals(PmStatus.ACTOR_USER, saved.getActorType(), "web 会话缺省 actorType=user");
    }

    @Test
    void create_apiKeySnapshot_defaultsActorAgent_andExplicitActorTypeKept() {
        LoginAccount account = new LoginAccount();
        account.setId(currentAccountId);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmBadCase) inv.getArgument(0)).setId(badCaseId);
            return true;
        }).when(pmBadCaseService).save(any(PmBadCase.class));

        service.create(new PmBadCaseCreateDto(projectId, taskId, null, null, "c", null,
                PmStatus.BADCASE_SOURCE_TEST, null, PmStatus.BADCASE_STATUS_CHECKLIST, null));
        ArgumentCaptor<PmBadCase> captor = ArgumentCaptor.forClass(PmBadCase.class);
        verify(pmBadCaseService).save(captor.capture());
        assertEquals(PmStatus.ACTOR_AGENT, captor.getValue().getActorType(), "API Key 认证缺省 actorType=agent");
        assertEquals(PmStatus.BADCASE_STATUS_CHECKLIST, captor.getValue().getStatus(), "显式 status 保留");

        service.create(new PmBadCaseCreateDto(projectId, taskId, null, null, "c", null,
                PmStatus.BADCASE_SOURCE_TEST, null, null, PmStatus.ACTOR_USER));
        ArgumentCaptor<PmBadCase> captor2 = ArgumentCaptor.forClass(PmBadCase.class);
        verify(pmBadCaseService, times(2)).save(captor2.capture());
        assertEquals(PmStatus.ACTOR_USER, captor2.getAllValues().get(1).getActorType(), "显式 actorType 保留");
    }

    @Test
    void create_permissionDenied403() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:badcase:create"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.BADCASE_CREATE);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(
                new PmBadCaseCreateDto(projectId, taskId, null, null, "c", null,
                        PmStatus.BADCASE_SOURCE_BACKEND, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(pmBadCaseService, never()).save(any(PmBadCase.class));
    }

    // ==================== PUT /api/pm/bad-case/{id} ====================

    @Test
    void update_success_conditionalUpdateWithVersion_andResolvesProjectIdFromEntity() {
        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(badCase(2L), badCase(3L));
        UpdateChain<PmBadCase> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmBadCase.class)).thenReturn(chain);
            PmBadCaseVO vo = service.update(badCaseId, new PmBadCaseUpdateDto(2L, "新内容", "新经验",
                    PmStatus.BADCASE_SOURCE_FRONTEND, PmStatus.BADCASE_CATEGORY_CONVENTION,
                    PmStatus.BADCASE_STATUS_PROCESSED));
            assertEquals(badCaseId, vo.id());
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.BADCASE_UPDATE);
        verify(chain).set(PM_BAD_CASE.CONTENT, "新内容");
        verify(chain).set(PM_BAD_CASE.LESSON, "新经验");
        verify(chain).set(PM_BAD_CASE.SOURCE, PmStatus.BADCASE_SOURCE_FRONTEND);
        verify(chain).set(PM_BAD_CASE.CATEGORY, PmStatus.BADCASE_CATEGORY_CONVENTION);
        verify(chain).set(PM_BAD_CASE.STATUS, PmStatus.BADCASE_STATUS_PROCESSED);
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        java.util.List<Object> values = new java.util.ArrayList<>();
        values.add(whereCaptor.getValue().getValue());
        andCaptor.getAllValues().forEach(c -> values.add(c.getValue()));
        assertTrue(values.contains(badCaseId) && values.contains(2L) && values.contains(0),
                "条件更新必须带 id + version=2 + deleted=0: " + values);
    }

    @Test
    void update_notFound404_permission403_zeroRows409() {
        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.update(badCaseId,
                new PmBadCaseUpdateDto(0L, "c", null, PmStatus.BADCASE_SOURCE_BACKEND, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());
        verify(projectPermissionService, never()).require(any(), anyString());

        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(badCase(0L));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:badcase:update"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.BADCASE_UPDATE);
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.update(badCaseId,
                new PmBadCaseUpdateDto(0L, "c", null, PmStatus.BADCASE_SOURCE_BACKEND, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());

        org.mockito.Mockito.reset(projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        UpdateChain<PmBadCase> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmBadCase.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class, () -> service.update(badCaseId,
                    new PmBadCaseUpdateDto(7L, "c", null, PmStatus.BADCASE_SOURCE_BACKEND, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
    }

    // ==================== DELETE /api/pm/bad-case/{id} ====================

    @Test
    void delete_success_logicalDeleteWithVersion() {
        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(badCase(1L));
        UpdateChain<PmBadCase> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmBadCase.class)).thenReturn(chain);
            assertTrue(service.delete(badCaseId, new DeletePmBadCaseReq(1L)));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.BADCASE_DELETE);
        verify(chain).set(PM_BAD_CASE.DELETED, 1);
        verify(chain).set(eq(PM_BAD_CASE.DELETE_TIME), any());
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        java.util.List<Object> values = new java.util.ArrayList<>();
        values.add(whereCaptor.getValue().getValue());
        andCaptor.getAllValues().forEach(c -> values.add(c.getValue()));
        assertTrue(values.contains(badCaseId) && values.contains(1L) && values.contains(0),
                "逻辑删条件必须带 id + version=1 + deleted=0: " + values);
        verify(chain).update();
    }

    @Test
    void delete_notFound404_permission403_zeroRows409() {
        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.delete(badCaseId, new DeletePmBadCaseReq(0L)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmBadCaseMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(badCase(0L));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:badcase:delete"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.BADCASE_DELETE);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.delete(badCaseId, new DeletePmBadCaseReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());

        org.mockito.Mockito.reset(projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        UpdateChain<PmBadCase> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmBadCase.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class,
                    () -> service.delete(badCaseId, new DeletePmBadCaseReq(4L)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
    }
}
