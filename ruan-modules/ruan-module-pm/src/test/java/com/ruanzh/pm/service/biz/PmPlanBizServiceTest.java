package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.entity.PmPlan;
import com.ruanzh.pm.entity.dto.DeletePmPlanReq;
import com.ruanzh.pm.entity.dto.PmPlanCreateDto;
import com.ruanzh.pm.entity.dto.PmPlanUpdateDto;
import com.ruanzh.pm.entity.vo.PmPlanVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmPlanService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmPlanTableDef.PM_PLAN;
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
 * {@link PmPlanBizService} 单测（Mockito，不连 DB）：§6.2 四个端点：
 * 列表（项目成员）、新建（pm:plan:create）、修改（pm:plan:update + version 命中 0 行 409）、
 * 删除（pm:plan:delete + version 命中 0 行 409）；权限拒绝（404 非成员 / 403 无码）与日期校验。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmPlanBizServiceTest {

    @Mock
    private PmPlanService pmPlanService;
    @Mock
    private PmPlanMapper pmPlanMapper;
    @Mock
    private ProjectPermissionService projectPermissionService;

    private PmPlanBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID planId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmPlanBizService(pmPlanService, pmPlanMapper, projectPermissionService);
    }

    private static PmPlan plan(UUID id, UUID projectId) {
        PmPlan plan = new PmPlan();
        plan.setId(id);
        plan.setProjectId(projectId);
        plan.setName("迭代1");
        plan.setGoal("目标");
        plan.setStartDate(LocalDate.of(2026, 1, 1));
        plan.setEndDate(LocalDate.of(2026, 1, 31));
        plan.setStatus("planned");
        plan.setVersion(0L);
        return plan;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmPlan> chainMock(boolean updated) {
        UpdateChain<PmPlan> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    private static String renderWhere(UpdateChain<PmPlan> chain) {
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, org.mockito.Mockito.atLeastOnce()).and(andCaptor.capture());
        QueryCondition all = whereCaptor.getValue();
        for (QueryCondition c : andCaptor.getAllValues()) {
            all = all.and(c);
        }
        return all.toSql(List.of(new com.mybatisflex.core.query.QueryTable("pm_plan")),
                new RuanDataPermissionDialect());
    }

    // ==================== GET /api/pm/project/{projectId}/plans ====================

    @Test
    void list_memberVisibleProject_returnsPlans() {
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(new com.ruanzh.pm.entity.PmProject());
        when(pmPlanMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(plan(planId, projectId)));

        List<PmPlanVO> list = service.list(projectId);

        assertEquals(1, list.size());
        assertEquals(planId, list.get(0).id());
        assertEquals(projectId, list.get(0).projectId());
        assertEquals("迭代1", list.get(0).name());
        verify(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.PLAN_READ);
        verify(projectPermissionService).requireVisibleProject(projectId);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmPlanMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("`project_id` ="), "按项目过滤计划: " + sql);
    }

    @Test
    void list_nonMemberOrDeletedProject_404() {
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.list(projectId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(pmPlanMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    @Test
    void list_apiKeyReadCodeDenied_stopsBeforeVisibilityAndQuery() {
        doThrow(ApiKeyAuthException.forbidden("API Key 无此接口权限码: pm:plan:read"))
                .when(projectPermissionService).requireApiKeyProjectRead(projectId, PmPermissionCodes.PLAN_READ);
        ApiKeyAuthException ex = assertThrows(
                ApiKeyAuthException.class, () -> service.list(projectId));
        assertEquals(403, ex.getStatus());
        verify(projectPermissionService, never()).requireVisibleProject(any());
        verify(pmPlanMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    // ==================== POST /api/pm/project/{projectId}/plans ====================

    @Test
    void create_requiresPlanCreatePermission_andDefaultsStatusPlanned() {
        PmPlan reloaded = plan(planId, projectId);
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(reloaded);
        doAnswer(inv -> {
            ((PmPlan) inv.getArgument(0)).setId(planId);
            return true;
        }).when(pmPlanService).save(any(PmPlan.class));

        PmPlanVO vo = service.create(projectId, new PmPlanCreateDto("迭代1", "目标",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null));

        assertEquals(planId, vo.id());
        assertEquals("planned", vo.status(), "status 缺省 default planned");
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PLAN_CREATE);
        ArgumentCaptor<PmPlan> captor = ArgumentCaptor.forClass(PmPlan.class);
        verify(pmPlanService).save(captor.capture());
        assertEquals(projectId, captor.getValue().getProjectId());
        assertEquals("planned", captor.getValue().getStatus());
    }

    @Test
    void create_withStatusActive_keepsProvidedStatus() {
        PmPlan reloaded = plan(planId, projectId);
        reloaded.setStatus("active");
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(reloaded);
        doAnswer(inv -> {
            ((PmPlan) inv.getArgument(0)).setId(planId);
            return true;
        }).when(pmPlanService).save(any(PmPlan.class));
        PmPlanVO vo = service.create(projectId, new PmPlanCreateDto("迭代1", null, null, null, "active"));
        assertEquals("active", vo.status());
    }

    @Test
    void create_permissionDenied403_andNonMember404() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:plan:create"))
                .when(projectPermissionService).require(eq(projectId), eq(PmPermissionCodes.PLAN_CREATE));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(projectId, new PmPlanCreateDto("n", null, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(pmPlanService, never()).save(any(PmPlan.class));

        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员"))
                .when(projectPermissionService).require(eq(projectId), anyString());
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.create(projectId, new PmPlanCreateDto("n", null, null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());
    }

    @Test
    void create_endDateBeforeStartDate_400() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(projectId, new PmPlanCreateDto("n", null,
                        LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("结束日期"), ex.getMessage());
    }

    // ==================== PUT /api/pm/plan/{id} ====================

    @Test
    void update_loadsPlan_resolvesProjectId_conditionalUpdateWithVersion() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan(planId, projectId));
        UpdateChain<PmPlan> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmPlan.class)).thenReturn(chain);
            PmPlanVO vo = service.update(planId, new PmPlanUpdateDto(0L, "迭代2", "新目标",
                    LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), null));
            assertEquals(planId, vo.id());
        }
        // 项目域权限按实体解析出的 projectId 动态查
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PLAN_UPDATE);
        verify(chain).set(PM_PLAN.NAME, "迭代2");
        verify(chain).set(PM_PLAN.GOAL, "新目标");
        verify(chain).set(PM_PLAN.START_DATE, LocalDate.of(2026, 2, 1));
        verify(chain).set(PM_PLAN.END_DATE, LocalDate.of(2026, 2, 28));
        verify(chain).set(PM_PLAN.STATUS, "planned");
        String rendered = renderWhere(chain);
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?") && rendered.contains("`id` = ?"),
                "条件更新必须带 version/deleted/id: " + rendered);
        verify(chain).update();
    }

    @Test
    void update_planNotFound_404_beforePermission() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(planId, new PmPlanUpdateDto(0L, "n", null, null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(projectPermissionService, never()).require(any(), anyString());
    }

    @Test
    void update_zeroRowsAffected_409() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan(planId, projectId));
        UpdateChain<PmPlan> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmPlan.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.update(planId, new PmPlanUpdateDto(5L, "n", null, null, null, null)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex.getMessage());
        }
    }

    @Test
    void update_permissionDenied403() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan(planId, projectId));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:plan:update"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.PLAN_UPDATE);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(planId, new PmPlanUpdateDto(0L, "n", null, null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    // ==================== DELETE /api/pm/plan/{id} ====================

    @Test
    void delete_logicalDeleteWithVersion_requiresPlanDeletePermission() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan(planId, projectId));
        UpdateChain<PmPlan> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmPlan.class)).thenReturn(chain);
            assertTrue(service.delete(planId, new DeletePmPlanReq(0L)));
        }
        verify(projectPermissionService).require(projectId, PmPermissionCodes.PLAN_DELETE);
        verify(chain).set(PM_PLAN.DELETED, 1);
        verify(chain).set(eq(PM_PLAN.DELETE_TIME), any());
        String rendered = renderWhere(chain);
        assertTrue(rendered.contains("`version` = ?") && rendered.contains("`deleted` = ?"),
                "逻辑删必须带 version/deleted=0: " + rendered);
        verify(chain).update();
    }

    @Test
    void delete_planNotFound404_zeroRowsAffected409() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.delete(planId, new DeletePmPlanReq(0L)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan(planId, projectId));
        UpdateChain<PmPlan> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmPlan.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class,
                    () -> service.delete(planId, new DeletePmPlanReq(7L)));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
    }

    @Test
    void delete_permissionDenied403() {
        when(pmPlanMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(plan(planId, projectId));
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:plan:delete"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.PLAN_DELETE);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.delete(planId, new DeletePmPlanReq(0L)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }
}
