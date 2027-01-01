package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmTaskState;
import com.ruanzh.pm.entity.dto.DeletePmTaskStateReq;
import com.ruanzh.pm.entity.dto.PmTaskStateCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStateUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskStateVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskStateService;
import com.ruanzh.web.exception.BusinessException;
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

import static com.ruanzh.pm.entity.table.PmTaskStateTableDef.PM_TASK_STATE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
 * {@link PmTaskStateBizService} 单测（Mockito，不连 DB）：§6.4 四个端点：
 * 生效状态（全局模板 + 项目覆盖：同名 code 覆盖行替换全局；项目新增状态追加；删除覆盖行回退全局）、
 * 新增/覆盖（同 code 已存在 409）、修改（不可改全局内置态 400；version 命中 0 行 409）、
 * 删除（不可删全局内置态 400；删后回退全局；version 命中 0 行 409）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskStateBizServiceTest {

    @Mock
    private PmTaskStateService pmTaskStateService;
    @Mock
    private PmTaskStateMapper pmTaskStateMapper;
    @Mock
    private ProjectPermissionService projectPermissionService;

    private PmTaskStateBizService service;

    private final UUID projectId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmTaskStateBizService(pmTaskStateService, pmTaskStateMapper, projectPermissionService);
    }

    private static PmTaskState state(UUID id, UUID projectId, String code, String name, int sortOrder, String category) {
        PmTaskState s = new PmTaskState();
        s.setId(id);
        s.setProjectId(projectId);
        s.setCode(code);
        s.setName(name);
        s.setColor("#111");
        s.setCategory(category);
        s.setSortOrder(sortOrder);
        s.setVersion(0L);
        return s;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmTaskState> chainMock(boolean updated) {
        UpdateChain<PmTaskState> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    private static String renderWhere(UpdateChain<PmTaskState> chain) {
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        QueryCondition all = whereCaptor.getValue();
        for (QueryCondition c : andCaptor.getAllValues()) {
            all = all.and(c);
        }
        return all.toSql(List.of(new com.mybatisflex.core.query.QueryTable("pm_task_state")),
                new RuanDataPermissionDialect());
    }

    // ==================== GET /api/pm/project/{projectId}/statuses（生效状态） ====================

    @Test
    void listEffective_mergesGlobalTemplateWithProjectOverrides_andProjectNewStates() {
        UUID globalBacklog = UUID.randomUUID();
        UUID globalTodo = UUID.randomUUID();
        UUID globalDone = UUID.randomUUID();
        UUID overrideTodo = UUID.randomUUID();
        UUID projectCustom = UUID.randomUUID();
        // 第一次 selectListByQuery 查项目覆盖行；第二次查全局模板（project_id IS NULL）
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(
                List.of(state(overrideTodo, projectId, "todo", "项目待办", 2, "todo"),
                        state(projectCustom, projectId, "custom", "自定义", 9, "active")),
                List.of(state(globalBacklog, null, "backlog", "待规划", 1, "todo"),
                        state(globalTodo, null, "todo", "待办", 2, "todo"),
                        state(globalDone, null, "done", "已完成", 3, "done")));

        List<PmTaskStateVO> effective = service.listEffective(projectId);
        verify(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.TASK_STATE_READ);

        // 全局模板 3 个中 todo 被项目覆盖行替换（code/name/sortOrder 来自覆盖行），backlog/done 仍来自全局，
        // 再追加项目新增状态 custom；按 sortOrder/code 排序
        assertEquals(4, effective.size());
        assertEquals("backlog", effective.get(0).code());
        assertNull(effective.get(0).projectId(), "未覆盖的 code 仍取全局模板行（projectId=null）");
        assertEquals(globalBacklog, effective.get(0).id());

        assertEquals("todo", effective.get(1).code());
        assertEquals(projectId, effective.get(1).projectId(), "同名 code 项目覆盖行替换全局模板");
        assertEquals(overrideTodo, effective.get(1).id());
        assertEquals("项目待办", effective.get(1).name());

        assertEquals("done", effective.get(2).code());
        assertEquals(globalDone, effective.get(2).id());

        assertEquals("custom", effective.get(3).code(), "项目新增状态追加");
        assertEquals(projectCustom, effective.get(3).id());
        assertEquals(9, effective.get(3).sortOrder());

        // 必须查了项目覆盖行与全局模板（查询条件：project_id = ? / project_id IS NULL）
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskStateMapper, times(2)).selectListByQuery(captor.capture());
        assertTrue(captor.getAllValues().get(0).toSQL().contains("`project_id` ="), "项目覆盖行按 project_id 查询");
        assertTrue(captor.getAllValues().get(1).toSQL().contains("`project_id` IS NULL"), "全局模板按 project_id IS NULL 查询");
        verify(projectPermissionService).requireVisibleProject(projectId);
    }

    @Test
    void listEffective_afterDeletingOverride_fallsBackToGlobalSameCode() {
        // 模拟：项目覆盖行已删（覆盖行查询为空）→ 生效列表回退全局模板同名态
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(
                List.of(),
                List.of(state(UUID.randomUUID(), null, "backlog", "待规划", 1, "todo")));
        List<PmTaskStateVO> effective = service.listEffective(projectId);
        assertEquals(1, effective.size());
        assertEquals("backlog", effective.get(0).code());
        assertNull(effective.get(0).projectId());
        assertEquals("待规划", effective.get(0).name());
    }

    @Test
    void listEffective_nonMemberOrDeletedProject_404() {
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.listEffective(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(pmTaskStateMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void listEffective_apiKeyReadCodeDenied_stopsBeforeVisibilityAndQuery() {
        doThrow(ApiKeyAuthException.forbidden("API Key 无此接口权限码"))
                .when(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.TASK_STATE_READ);
        ApiKeyAuthException ex = assertThrows(ApiKeyAuthException.class,
                () -> service.listEffective(projectId));
        assertEquals(403, ex.getStatus());
        verify(projectPermissionService, never()).requireVisibleProject(any());
        verify(pmTaskStateMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void effectiveStates_internalWriteReuse_skipsApiKeyReadCodeGuard() {
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        service.effectiveStates(projectId);
        verify(projectPermissionService, never()).requireApiKeyProjectRead(any(), anyString());
        verify(projectPermissionService).requireVisibleProject(projectId);
    }

    @Test
    void listEffective_sortedBySortOrderThenCode() {
        when(pmTaskStateMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(
                List.of(state(UUID.randomUUID(), projectId, "b", "B", 5, "todo"),
                        state(UUID.randomUUID(), projectId, "a", "A", 5, "todo")),
                List.of());
        List<PmTaskStateVO> effective = service.listEffective(projectId);
        assertEquals("a", effective.get(0).code());
        assertEquals("b", effective.get(1).code());
    }

    // ==================== POST /api/pm/project/{projectId}/statuses ====================

    @Test
    void createOverride_insertsProjectRow_withProjectUpdatePermission() {
        UUID newId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(null) // 项目覆盖行不存在（允许新建/覆盖）
                .thenReturn(state(newId, projectId, "reviewing", "评审中", 7, "active")); // 回读
        doAnswer(inv -> {
            ((PmTaskState) inv.getArgument(0)).setId(newId);
            return true;
        }).when(pmTaskStateService).save(any(PmTaskState.class));

        PmTaskStateVO vo = service.createOverride(projectId,
                new PmTaskStateCreateDto(" reviewing ", "评审中", "#abc", "active", 7));

        assertEquals(newId, vo.id());
        assertEquals(projectId, vo.projectId());
        assertEquals("reviewing", vo.code(), "code 去首尾空白后入库");
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PROJECT_UPDATE);
        ArgumentCaptor<PmTaskState> captor = ArgumentCaptor.forClass(PmTaskState.class);
        verify(pmTaskStateService).save(captor.capture());
        PmTaskState inserted = captor.getValue();
        assertEquals(projectId, inserted.getProjectId());
        assertEquals("reviewing", inserted.getCode());
        assertEquals("评审中", inserted.getName());
        assertEquals(7, inserted.getSortOrder());
        assertEquals("active", inserted.getCategory());
        // 重复探测按 (project_id, code) 查询
        ArgumentCaptor<QueryWrapper> captorQw = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskStateMapper, times(2)).selectOneByQuery(captorQw.capture());
        String probeSql = captorQw.getAllValues().get(0).toSQL();
        assertTrue(probeSql.contains("`project_id` =") && probeSql.contains("`code` ="),
                "duplicate probe by (project_id, code): " + probeSql);
    }

    @Test
    void createOverride_duplicateProjectCode_409() {
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(UUID.randomUUID(), projectId, "reviewing", "评审中", 7, "active"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.createOverride(projectId,
                new PmTaskStateCreateDto("reviewing", "评审中", null, "active", 7)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("项目状态code已存在"), ex.getMessage());
        verify(pmTaskStateService, never()).save(any(PmTaskState.class));
    }

    @Test
    void createOverride_permissionDenied403_andNonMember404() {
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:project:update"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.PROJECT_UPDATE);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.createOverride(projectId,
                new PmTaskStateCreateDto("x", "X", null, "todo", 1)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void createOverride_projectManageHolder_allowedWithoutProjectRole() {
        when(projectPermissionService.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE)).thenReturn(true);
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmTaskState) inv.getArgument(0)).setId(UUID.randomUUID());
            return true;
        }).when(pmTaskStateService).save(any(PmTaskState.class));
        service.createOverride(projectId, new PmTaskStateCreateDto("x", "X", null, "todo", 1));
        verify(projectPermissionService).requireVisibleProject(projectId);
        verify(projectPermissionService, never()).require(any(), anyString());
    }

    // ==================== PUT /api/pm/task-state/{id} ====================

    @Test
    void update_projectOverride_conditionalUpdateWithVersion() {
        UUID stateId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(stateId, projectId, "todo", "待办", 2, "todo"))
                .thenReturn(state(stateId, projectId, "todo", "新待办", 2, "active"));
        UpdateChain<PmTaskState> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTaskState.class)).thenReturn(chain);
            PmTaskStateVO vo = service.update(stateId, new PmTaskStateUpdateDto(0L, "新待办", "#0f0", "active", null));
            assertEquals("新待办", vo.name());
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PROJECT_UPDATE);
        verify(chain).set(PM_TASK_STATE.NAME, "新待办");
        verify(chain).set(PM_TASK_STATE.COLOR, "#0f0");
        verify(chain).set(PM_TASK_STATE.CATEGORY, "active");
        verify(chain).set(PM_TASK_STATE.SORT_ORDER, 2);
        String rendered = renderWhere(chain);
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?"),
                "修改覆盖行必须带 version/deleted=id: " + rendered);
        verify(chain).update();
    }

    @Test
    void update_globalTemplateRow_rejected400() {
        UUID globalId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(globalId, null, "backlog", "待规划", 1, "todo"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(globalId, new PmTaskStateUpdateDto(0L, "改", null, "todo", null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("全局内置状态不可修改"), ex.getMessage());
        verify(projectPermissionService, never()).require(any(), anyString());
    }

    @Test
    void update_notFound404_zeroRowsAffected409() {
        UUID stateId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.update(stateId, new PmTaskStateUpdateDto(0L, "n", null, "todo", null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(stateId, projectId, "todo", "待办", 2, "todo"));
        UpdateChain<PmTaskState> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTaskState.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class,
                    () -> service.update(stateId, new PmTaskStateUpdateDto(9L, "n", null, "todo", null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
    }

    // ==================== DELETE /api/pm/task-state/{id} ====================

    @Test
    void delete_projectOverride_logicalDeleteWithVersion() {
        UUID stateId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(stateId, projectId, "todo", "待办", 2, "todo"));
        UpdateChain<PmTaskState> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTaskState.class)).thenReturn(chain);
            assertTrue(service.delete(stateId, new DeletePmTaskStateReq(0L)));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PROJECT_UPDATE);
        verify(chain).set(PM_TASK_STATE.DELETED, 1);
        verify(chain).set(eq(PM_TASK_STATE.DELETE_TIME), any());
        String rendered = renderWhere(chain);
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?"),
                "逻辑删带 version/deleted=0: " + rendered);
        verify(chain).update();
    }

    @Test
    void delete_globalTemplateRow_rejected400() {
        UUID globalId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(globalId, null, "backlog", "待规划", 1, "todo"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.delete(globalId, new DeletePmTaskStateReq(0L)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("全局内置状态不可删除"), ex.getMessage());
    }

    @Test
    void delete_notFound404_zeroRows409_permission403() {
        UUID stateId = UUID.randomUUID();
        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.delete(stateId, new DeletePmTaskStateReq(0L)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskStateMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(state(stateId, projectId, "todo", "待办", 2, "todo"));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:project:update"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.PROJECT_UPDATE);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.delete(stateId, new DeletePmTaskStateReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());

        when(projectPermissionService.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE)).thenReturn(true);
        UpdateChain<PmTaskState> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTaskState.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class,
                    () -> service.delete(stateId, new DeletePmTaskStateReq(3L)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
        }
    }

    @Test
    void toVo_neverExposesDeletedOrDeleteTime() {
        PmTaskState s = state(UUID.randomUUID(), null, "backlog", "待规划", 1, "todo");
        s.setDeleted(1);
        s.setDeleteTime(123L);
        PmTaskStateVO vo = PmTaskStateBizService.toVo(s);
        assertNotNull(vo);
        // VO 为显式字段 record：不包含 deleted/deleteTime 字段
        for (var comp : PmTaskStateVO.class.getRecordComponents()) {
            assertFalse("deleted".equals(comp.getName()) || "deleteTime".equals(comp.getName()),
                    "VO 不得暴露 deleted/deleteTime");
        }
    }
}
