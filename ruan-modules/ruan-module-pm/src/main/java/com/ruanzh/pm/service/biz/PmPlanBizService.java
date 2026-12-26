package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.entity.PmPlan;
import com.ruanzh.pm.entity.dto.DeletePmPlanReq;
import com.ruanzh.pm.entity.dto.PmPlanCreateDto;
import com.ruanzh.pm.entity.dto.PmPlanUpdateDto;
import com.ruanzh.pm.entity.vo.PmPlanVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmPlanService;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmPlanTableDef.PM_PLAN;

/**
 * 计划/排期业务服务（{@code pm_plan}，PM 技术设计 §6.2 / §6.6）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/project/{projectId}/plans}：项目成员（或 superAdmin / {@code pm:project:manage}）
 *         可读，按项目维度数据权限过滤（{@link ProjectPermissionService#requireVisibleProject}）；</li>
 *     <li>{@code POST /api/pm/project/{projectId}/plans}：项目域 {@code pm:plan:create}；</li>
 *     <li>{@code PUT /api/pm/plan/{id}}：项目域 {@code pm:plan:update}（先按 id 查实体再解析其 projectId，
 *         受项目维度过滤）；{@code version} 条件更新命中 0 行 → 409；</li>
 *     <li>{@code DELETE /api/pm/plan/{id}}：项目域 {@code pm:plan:delete}；逻辑删带 {@code version} 条件
 *         （{@code deleted=1, delete_time=毫秒}），命中 0 行 → 409。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmPlanBizService {

    private final PmPlanService pmPlanService;
    private final PmPlanMapper pmPlanMapper;
    private final ProjectPermissionService projectPermissionService;

    /**
     * 项目计划列表（web：项目成员可读；API Key：须传 projectId 且具备 pm:plan:read）。
     *
     * @param projectId 项目 ID
     * @return 计划列表（按 created 倒序）
     */
    public List<PmPlanVO> list(UUID projectId) {
        // API Key 请求须具备 pm:plan:read（key 侧上限 ∩ 项目角色），web 维持原可见性校验
        projectPermissionService.requireApiKeyProjectRead(projectId, PmPermissionCodes.PLAN_READ);
        projectPermissionService.requireVisibleProject(projectId);
        List<PmPlan> plans = pmPlanMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PLAN.PROJECT_ID.eq(projectId))
                .orderBy(PM_PLAN.CREATED.desc(), PM_PLAN.ID.desc()));
        List<PmPlanVO> result = new ArrayList<>();
        if (plans != null) {
            for (PmPlan plan : plans) {
                if (plan != null) {
                    result.add(toVo(plan));
                }
            }
        }
        return result;
    }

    /**
     * 新建计划（项目域 {@code pm:plan:create}）。
     *
     * @param projectId 项目 ID
     * @param dto       创建参数
     * @return 新建计划 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmPlanVO create(UUID projectId, PmPlanCreateDto dto) {
        projectPermissionService.require(projectId, PmPermissionCodes.PLAN_CREATE);
        assertDateRange(dto.startDate(), dto.endDate());
        PmPlan plan = new PmPlan();
        plan.setProjectId(projectId);
        plan.setName(dto.name().trim());
        plan.setGoal(dto.goal());
        plan.setStartDate(dto.startDate());
        plan.setEndDate(dto.endDate());
        plan.setStatus(dto.status() == null || dto.status().isBlank()
                ? PmStatus.PLAN_PLANNED : dto.status().trim());
        pmPlanService.save(plan);
        PmPlan saved = reloadPlan(plan.getId());
        return toVo(saved != null ? saved : plan);
    }

    /**
     * 修改计划（项目域 {@code pm:plan:update}；{@code version} 条件更新，命中 0 行 → 409）。
     *
     * @param id  计划 ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的计划 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmPlanVO update(UUID id, PmPlanUpdateDto dto) {
        PmPlan existing = requirePlan(id);
        projectPermissionService.require(existing.getProjectId(), PmPermissionCodes.PLAN_UPDATE);
        assertDateRange(dto.startDate(), dto.endDate());
        String status = dto.status() == null || dto.status().isBlank()
                ? existing.getStatus() : dto.status().trim();
        boolean updated = UpdateChain.of(PmPlan.class)
                .set(PM_PLAN.NAME, dto.name().trim())
                .set(PM_PLAN.GOAL, dto.goal())
                .set(PM_PLAN.START_DATE, dto.startDate())
                .set(PM_PLAN.END_DATE, dto.endDate())
                .set(PM_PLAN.STATUS, status)
                .where(PM_PLAN.ID.eq(id))
                .and(PM_PLAN.VERSION.eq(dto.version()))
                .and(PM_PLAN.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        PmPlan fresh = reloadPlan(id);
        return toVo(fresh != null ? fresh : existing);
    }

    /**
     * 逻辑删计划（项目域 {@code pm:plan:delete}；{@code version} 条件删，命中 0 行 → 409）。
     *
     * @param id  计划 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(UUID id, DeletePmPlanReq req) {
        PmPlan existing = requirePlan(id);
        projectPermissionService.require(existing.getProjectId(), PmPermissionCodes.PLAN_DELETE);
        boolean updated = UpdateChain.of(PmPlan.class)
                .set(PM_PLAN.DELETED, 1)
                .set(PM_PLAN.DELETE_TIME, System.currentTimeMillis())
                .where(PM_PLAN.ID.eq(id))
                .and(PM_PLAN.VERSION.eq(req.version()))
                .and(PM_PLAN.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        return true;
    }

    // ======================= 内部辅助 =======================

    /** 按 ID 加载计划（受项目维度数据权限过滤；不可见/已删 → 404）。 */
    private PmPlan requirePlan(UUID id) {
        PmPlan plan = pmPlanMapper == null || id == null ? null
                : pmPlanMapper.selectOneByQuery(QueryWrapper.create().where(PM_PLAN.ID.eq(id)));
        if (plan == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在");
        }
        return plan;
    }

    /** 回读计划（更新/创建后拿 DB 生成的审计字段）。 */
    private PmPlan reloadPlan(UUID id) {
        return pmPlanMapper.selectOneByQuery(QueryWrapper.create().where(PM_PLAN.ID.eq(id)));
    }

    /** 计划起止日期校验：同时给出时结束日期不得早于开始日期。 */
    private static void assertDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "计划结束日期不能早于开始日期");
        }
    }

    /** 实体 → VO（响应不暴露 deleted/delete_time）。 */
    static PmPlanVO toVo(PmPlan entity) {
        if (entity == null) {
            return null;
        }
        return new PmPlanVO(entity.getId(), entity.getProjectId(), entity.getName(), entity.getGoal(),
                entity.getStartDate(), entity.getEndDate(), entity.getStatus(), entity.getCreated(),
                entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion());
    }
}
