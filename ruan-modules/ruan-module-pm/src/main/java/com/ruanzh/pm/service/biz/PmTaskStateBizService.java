package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmTaskStateTableDef.PM_TASK_STATE;

/**
 * 任务状态字典业务服务（{@code pm_task_state}，PM 技术设计 §6.4 / §6.6，状态可配置、无流程控制）。
 *
 * <p><b>生效状态 = 全局模板 + 项目覆盖</b>：</p>
 * <ul>
 *     <li>全局模板行 {@code project_id IS NULL}（V28 种子 11 个预设态）——只读，任何接口不可修改/删除；</li>
 *     <li>项目覆盖/新增行 {@code project_id = 项目}——同名 {@code code} 替换全局模板，未覆盖的 code 仍用全局行；
 *         删除项目覆盖行后回退全局模板同名态（删除为逻辑删，重插同 code 成为新的覆盖行）；</li>
 *     <li>新建项目时把全局模板复制为 11 个项目覆盖行（见 {@link PmProjectBizService#create}），因此新建项目
 *         的生效状态与全局模板一致，可改名称/颜色/顺序，删掉覆盖行即回退全局。</li>
 * </ul>
 *
 * <p><b>权限</b>：读（生效状态列表）项目成员 / superAdmin / {@code pm:project:manage}；写（新增/覆盖、
 * 修改、删除覆盖行）项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage}。</p>
 *
 * <p><b>并发</b>：修改/删除请求体必带 {@code version}，条件更新（UpdateChain）命中 0 行显式抛
 * {@code BusinessException(ErrorCode.CONFLICT, "数据已被其他用户修改，请刷新后重试")}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmTaskStateBizService {

    private final PmTaskStateService pmTaskStateService;
    private final PmTaskStateMapper pmTaskStateMapper;
    private final ProjectPermissionService projectPermissionService;

    /** 生效状态排序：sortOrder 升序（null 视 0），再按 code 升序稳定排序。 */
    private static final Comparator<PmTaskState> EFFECTIVE_ORDER = Comparator
            .comparingInt((PmTaskState s) -> s.getSortOrder() == null ? 0 : s.getSortOrder())
            .thenComparing(s -> s.getCode() == null ? "" : s.getCode());

    /**
     * 项目生效状态列表：全局模板 + 项目覆盖（同名 code 项目覆盖行替换全局模板；项目新增状态按 code 追加），
     * 按 sortOrder、code 升序排序。web 对项目成员 / superAdmin / {@code pm:project:manage} 放行；
     * API Key 另须具备 {@code pm:task-state:read}。
     *
     * @param projectId 项目 ID
     * @return 生效状态列表
     */
    public List<PmTaskStateVO> listEffective(UUID projectId) {
        projectPermissionService.requireApiKeyProjectRead(projectId, PmPermissionCodes.TASK_STATE_READ);
        return effectiveStates(projectId);
    }

    /**
     * 生效状态查询与合并（不重复判 API Key 读码）：供已按写权限判权的任务创建/改状态内部校验复用，
     * 避免只勾任务写码的 API Key 因内部状态合法性校验被额外要求 {@code pm:task-state:read}。
     */
    List<PmTaskStateVO> effectiveStates(UUID projectId) {
        projectPermissionService.requireVisibleProject(projectId);

        List<PmTaskState> projectRows = pmTaskStateMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_STATE.PROJECT_ID.eq(projectId)));
        Map<String, PmTaskState> overrideByCode = new LinkedHashMap<>();
        if (projectRows != null) {
            for (PmTaskState row : projectRows) {
                if (row != null && row.getCode() != null) {
                    overrideByCode.put(row.getCode(), row);
                }
            }
        }
        List<PmTaskState> globalRows = pmTaskStateMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_STATE.PROJECT_ID.isNull()));

        Map<String, PmTaskState> effectiveByCode = new LinkedHashMap<>();
        if (globalRows != null) {
            for (PmTaskState global : globalRows) {
                if (global != null && global.getCode() != null) {
                    // 同名 code 项目覆盖行替换全局模板；否则取全局模板行
                    effectiveByCode.put(global.getCode(), overrideByCode.getOrDefault(global.getCode(), global));
                }
            }
        }
        // 项目内新增状态（code 不在全局模板内；同名已在上一步覆盖）
        for (Map.Entry<String, PmTaskState> entry : overrideByCode.entrySet()) {
            effectiveByCode.putIfAbsent(entry.getKey(), entry.getValue());
        }
        List<PmTaskState> effective = new ArrayList<>(effectiveByCode.values());
        effective.sort(EFFECTIVE_ORDER);
        List<PmTaskStateVO> result = new ArrayList<>(effective.size());
        for (PmTaskState row : effective) {
            result.add(toVo(row));
        }
        return result;
    }

    /**
     * 项目新增/覆盖状态（项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage}）：
     * 以 {@code (projectId, code)} 建项目覆盖行（不修改全局模板行）；该项目已有同 code 覆盖行 → 409
     * （修改已有覆盖行走 {@code PUT /api/pm/task-state/{id}}）。
     *
     * @param projectId 项目 ID
     * @param dto       新增/覆盖参数
     * @return 新建的项目覆盖状态 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskStateVO createOverride(UUID projectId, PmTaskStateCreateDto dto) {
        requireProjectUpdate(projectId);
        String code = dto.code().trim();
        PmTaskState existing = pmTaskStateMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_TASK_STATE.PROJECT_ID.eq(projectId))
                .and(PM_TASK_STATE.CODE.eq(code)));
        if (existing != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "项目状态code已存在: " + code);
        }
        PmTaskState state = new PmTaskState();
        state.setProjectId(projectId);
        state.setCode(code);
        state.setName(dto.name().trim());
        state.setColor(dto.color());
        state.setCategory(dto.category().trim());
        state.setSortOrder(dto.sortOrder() == null ? 0 : dto.sortOrder());
        pmTaskStateService.save(state);
        PmTaskState saved = reload(state.getId());
        return toVo(saved != null ? saved : state);
    }

    /**
     * 修改项目覆盖状态（项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage}；
     * 全局模板行不可改 → 400；{@code version} 条件更新命中 0 行 → 409）。
     *
     * @param id  状态行 ID
     * @param dto 修改参数（version 必填）
     * @return 修改后的状态 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmTaskStateVO update(UUID id, PmTaskStateUpdateDto dto) {
        PmTaskState existing = requireState(id);
        if (existing.getProjectId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "全局内置状态不可修改");
        }
        requireProjectUpdate(existing.getProjectId());
        boolean updated = UpdateChain.of(PmTaskState.class)
                .set(PM_TASK_STATE.NAME, dto.name().trim())
                .set(PM_TASK_STATE.COLOR, dto.color())
                .set(PM_TASK_STATE.CATEGORY, dto.category().trim())
                .set(PM_TASK_STATE.SORT_ORDER, dto.sortOrder() == null ? existing.getSortOrder() : dto.sortOrder())
                .where(PM_TASK_STATE.ID.eq(id))
                .and(PM_TASK_STATE.VERSION.eq(dto.version()))
                .and(PM_TASK_STATE.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        PmTaskState fresh = reload(id);
        return toVo(fresh != null ? fresh : existing);
    }

    /**
     * 删除项目覆盖状态（项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage}；
     * <b>不可删全局内置态</b> → 400；删后回退全局同名态，{@code version} 条件删命中 0 行 → 409）。
     *
     * @param id  状态行 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(UUID id, DeletePmTaskStateReq req) {
        PmTaskState existing = requireState(id);
        if (existing.getProjectId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "全局内置状态不可删除");
        }
        requireProjectUpdate(existing.getProjectId());
        boolean updated = UpdateChain.of(PmTaskState.class)
                .set(PM_TASK_STATE.DELETED, 1)
                .set(PM_TASK_STATE.DELETE_TIME, System.currentTimeMillis())
                .where(PM_TASK_STATE.ID.eq(id))
                .and(PM_TASK_STATE.VERSION.eq(req.version()))
                .and(PM_TASK_STATE.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        return true;
    }

    // ======================= 内部辅助 =======================

    /**
     * 项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage} 判权：
     * 管理码持有者（superAdmin / 通配 / 权限集合含该码）→ 要求项目可见（否则 404）；
     * 否则走项目域 {@code require(projectId, pm:project:update)}（非成员/不存在 → 404，成员无码 → 403）。
     */
    private void requireProjectUpdate(UUID projectId) {
        if (projectPermissionService.hasSystemPermission(PmPermissionCodes.PROJECT_MANAGE)) {
            // API Key 系统域绕过分支防绕过：管理码必须也在 key.allowedPermissionCodes 内
            projectPermissionService.requireApiKeyPermission(PmPermissionCodes.PROJECT_MANAGE);
            projectPermissionService.requireVisibleProject(projectId);
            return;
        }
        projectPermissionService.require(projectId, PmPermissionCodes.PROJECT_UPDATE);
    }

    /** 按 ID 加载状态行（受项目维度数据权限过滤；不可见/已删 → 404）。 */
    private PmTaskState requireState(UUID id) {
        PmTaskState state = pmTaskStateMapper == null || id == null ? null
                : pmTaskStateMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK_STATE.ID.eq(id)));
        if (state == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "状态不存在");
        }
        return state;
    }

    private PmTaskState reload(UUID id) {
        return pmTaskStateMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK_STATE.ID.eq(id)));
    }

    /** 实体 → VO（响应不暴露 deleted/delete_time；全局模板行 projectId 为 null）。 */
    static PmTaskStateVO toVo(PmTaskState entity) {
        if (entity == null) {
            return null;
        }
        return new PmTaskStateVO(entity.getId(), entity.getProjectId(), entity.getCode(), entity.getName(),
                entity.getColor(), entity.getCategory(), entity.getSortOrder(), entity.getCreated(),
                entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion());
    }

}
