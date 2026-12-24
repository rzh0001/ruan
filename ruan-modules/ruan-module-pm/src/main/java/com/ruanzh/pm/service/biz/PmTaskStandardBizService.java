package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmTaskCaseMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmTaskCase;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.entity.dto.PmStandardStatusUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskCaseVO;
import com.ruanzh.pm.entity.vo.PmTaskStandardVO;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmTaskCaseTableDef.PM_TASK_CASE;
import static com.ruanzh.pm.entity.table.PmTaskStandardTableDef.PM_TASK_STANDARD;

/**
 * 验收标准/测试案例业务服务（{@code pm_task_standard} / {@code pm_task_case}，PM 技术设计 §4.6）。
 *
 * <p>验收标准状态勾选（{@code pending|passed|failed}）由具备验收权限（{@code pm:task:verify}）的项目成员在
 * 「评论+状态/标准」接口（{@code POST /api/pm/task/{id}/comments-with-status}）提交；本服务负责：</p>
 * <ul>
 *     <li>按 id 加载验收标准（受项目维度数据权限过滤；不属于该任务 → 400「验收标准不存在」）；</li>
 *     <li>逐条 {@code UpdateChain} 条件更新 {@code status}（WHERE id + version + deleted=0），命中 0 行 →
 *         409「数据已被其他用户修改，请刷新后重试」；</li>
 *     <li>生成标准变更的 {@code operation=edit} 活动（metadata 记 {@code field=standard:<id>, from, to}）；</li>
 *     <li>装配标准 VO（含 {@code cases}）。</li>
 * </ul>
 *
 * <p><b>无 DoD 门禁</b>：验收标准状态与任务状态解耦，允许跳步/回退，不绑定任务状态。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmTaskStandardBizService {

    private final PmTaskStandardMapper pmTaskStandardMapper;
    private final PmTaskCaseMapper pmTaskCaseMapper;
    private final PmTaskActivityLog pmTaskActivityLog;

    /**
     * 批量更新验收标准状态（同一事务内逐条条件更新；任一命中 0 行 → 409 并回滚）。
     *
     * @param taskId    所属任务 ID
     * @param projectId 所属项目 ID
     * @param items     验收标准状态更新项（id + status + version）
     * @param sessionId AI 会话 ID（可空，写入 edit 活动）
     * @param model     执行模型（可空，写入 edit 活动）
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyStatuses(UUID taskId, UUID projectId, java.util.List<PmStandardStatusUpdateDto> items,
                              String sessionId, String model) {
        if (items == null || items.isEmpty()) {
            return;
        }
        java.util.List<PmTaskActivityLog.FieldChange> changes = new ArrayList<>();
        for (PmStandardStatusUpdateDto item : items) {
            if (item == null || item.id() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验收标准ID不能为空");
            }
            if (item.version() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验收标准版本号不能为空");
            }
            String status = item.status() == null ? null : item.status().trim();
            if (status == null || status.isEmpty()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验收标准状态不能为空");
            }
            PmTaskStandard standard = pmTaskStandardMapper.selectOneByQuery(QueryWrapper.create()
                    .where(PM_TASK_STANDARD.ID.eq(item.id())));
            if (standard == null || !taskId.equals(standard.getTaskId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验收标准不存在: " + item.id());
            }
            if (status.equals(standard.getStatus())) {
                // 状态未变化：不写库、不记变更（幂等）
                continue;
            }
            boolean updated = UpdateChain.of(PmTaskStandard.class)
                    .set(PM_TASK_STANDARD.STATUS, status)
                    .where(PM_TASK_STANDARD.ID.eq(item.id()))
                    .and(PM_TASK_STANDARD.VERSION.eq(item.version()))
                    .and(PM_TASK_STANDARD.DELETED.eq(0))
                    .update();
            if (!updated) {
                throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
            }
            changes.add(new PmTaskActivityLog.FieldChange("standard:" + item.id(), standard.getStatus(), status));
        }
        if (!changes.isEmpty()) {
            pmTaskActivityLog.append(taskId, projectId, PmStatus.OP_EDIT, null,
                    PmTaskActivityLog.editMetadata(changes), sessionId, model);
        }
    }

    /**
     * 装配某任务的全部验收标准（含各自 {@code cases}；按 created 升序）。
     *
     * @param taskId 任务 ID
     * @return 验收标准 VO 列表
     */
    public java.util.List<PmTaskStandardVO> listByTask(UUID taskId) {
        java.util.List<PmTaskStandard> standards = pmTaskStandardMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_STANDARD.TASK_ID.eq(taskId))
                .orderBy(PM_TASK_STANDARD.CREATED.asc(), PM_TASK_STANDARD.ID.asc()));
        java.util.List<PmTaskStandardVO> result = new ArrayList<>();
        if (standards == null || standards.isEmpty()) {
            return result;
        }
        for (PmTaskStandard standard : standards) {
            if (standard != null) {
                result.add(toVo(standard, listCases(standard.getId())));
            }
        }
        return result;
    }

    /**
     * 某条验收标准下的测试案例（按 created 升序）。
     *
     * @param standardId 验收标准 ID
     * @return 测试案例 VO 列表
     */
    private java.util.List<PmTaskCaseVO> listCases(UUID standardId) {
        java.util.List<PmTaskCase> cases = pmTaskCaseMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_CASE.STANDARD_ID.eq(standardId))
                .orderBy(PM_TASK_CASE.CREATED.asc(), PM_TASK_CASE.ID.asc()));
        java.util.List<PmTaskCaseVO> result = new ArrayList<>();
        if (cases != null) {
            for (PmTaskCase c : cases) {
                if (c != null) {
                    result.add(toVo(c));
                }
            }
        }
        return result;
    }

    /**
     * 验收标准实体 → VO（含 cases；响应不暴露 deleted/delete_time）。
     *
     * @param entity 验收标准实体
     * @param cases  测试案例 VO 列表（可空）
     * @return VO
     */
    public static PmTaskStandardVO toVo(PmTaskStandard entity, java.util.List<PmTaskCaseVO> cases) {
        if (entity == null) {
            return null;
        }
        return new PmTaskStandardVO(entity.getId(), entity.getProjectId(), entity.getTaskId(),
                entity.getContent(), entity.getStatus(), cases == null ? new ArrayList<>() : cases,
                entity.getCreated(), entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(),
                entity.getVersion());
    }

    /**
     * 测试案例实体 → VO（响应不暴露 deleted/delete_time）。
     *
     * @param entity 测试案例实体
     * @return VO
     */
    public static PmTaskCaseVO toVo(PmTaskCase entity) {
        if (entity == null) {
            return null;
        }
        return new PmTaskCaseVO(entity.getId(), entity.getProjectId(), entity.getStandardId(),
                entity.getContent(), entity.getStatus(), entity.getCreated(), entity.getCreatedBy(),
                entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion());
    }
}
