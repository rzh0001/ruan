package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmBadCaseTableDef.PM_BAD_CASE;

/**
 * Bad Case 业务服务（{@code pm_bad_case}，PM 技术设计 §6.5 / §6.6）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/bad-case}：检索（筛选项 {@code projectId/source/category/status}，均可空）；
 *         数据权限由 {@code PmProjectScopeProvider} 自动过滤（普通用户仅自己参与项目；superAdmin /
 *         {@code pm:project:manage} 放行）；传 {@code projectId} 时先 {@code requireVisibleProject}
 *         （非成员/项目已删 → 404）；{@code status=checklist} 即经验库带入筛选；
 *         API Key 请求须传 {@code projectId} 且具备 {@code pm:badcase:read}（web 行为不变）；</li>
 *     <li>{@code POST /api/pm/bad-case}：记录（{@code pm:badcase:create}；{@code taskId} 必填（task_id NOT NULL）、
 *         {@code source} 必填；{@code status} 默认 {@code open}；{@code actorType} 缺省按认证方式推导
 *         web→user、API Key→agent）；</li>
 *     <li>{@code PUT /api/pm/bad-case/{id}}：修改（{@code pm:badcase:update}；带 {@code version}；
 *         可改 content/lesson/source/category/status；{@code projectId/taskId} 不可改）；</li>
 *     <li>{@code DELETE /api/pm/bad-case/{id}}：逻辑删（{@code pm:badcase:delete}；带 {@code version}；
 *         {@code deleted=1, delete_time=毫秒}）。</li>
 * </ul>
 *
 * <p>按 id 操作顺序：先查实体（受数据权限过滤；不可见/已删 → 404）→ 再按实体 {@code project_id} 调
 * {@link ProjectPermissionService#require(UUID, String)}（非成员 404、成员无码 403）→ 再 {@code UpdateChain}
 * 条件更新（WHERE id + version + deleted=0，命中 0 行 → 409「数据已被其他用户修改，请刷新后重试」）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmBadCaseBizService {

    private final PmBadCaseService pmBadCaseService;
    private final PmBadCaseMapper pmBadCaseMapper;
    private final ProjectPermissionService projectPermissionService;

    /**
     * 检索 Bad Case（按项目维度数据权限自动过滤；筛选项均可空）。
     *
     * @param queryDto 检索条件（projectId/source/category/status）
     * @return Bad Case 列表（按 created 倒序）
     */
    public List<PmBadCaseVO> search(PmBadCaseQueryDto queryDto) {
        projectPermissionService.requireCurrentAccountId();
        PmBadCaseQueryDto query = queryDto != null ? queryDto : new PmBadCaseQueryDto(null, null, null, null);
        // API Key 请求须显式传 projectId 且持有 pm:badcase:read（key 侧上限 ∩ 项目角色），web 维持原数据权限过滤
        projectPermissionService.requireApiKeyProjectRead(query.projectId(), PmPermissionCodes.BADCASE_READ);
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (query.projectId() != null) {
            // 传 projectId：须为可见项目（项目成员 / superAdmin / pm:project:manage），否则 404
            projectPermissionService.requireVisibleProject(query.projectId());
            queryWrapper.and(PM_BAD_CASE.PROJECT_ID.eq(query.projectId()));
        }
        if (query.source() != null && !query.source().isBlank()) {
            queryWrapper.and(PM_BAD_CASE.SOURCE.eq(query.source().trim()));
        }
        if (query.category() != null && !query.category().isBlank()) {
            queryWrapper.and(PM_BAD_CASE.CATEGORY.eq(query.category().trim()));
        }
        if (query.status() != null && !query.status().isBlank()) {
            // status=checklist 即经验库带入筛选（与 open/processed 同一等值筛选，无特殊分支）
            queryWrapper.and(PM_BAD_CASE.STATUS.eq(query.status().trim()));
        }
        queryWrapper.orderBy(PM_BAD_CASE.CREATED.desc(), PM_BAD_CASE.ID.desc());
        List<PmBadCase> rows = pmBadCaseMapper.selectListByQuery(queryWrapper);
        List<PmBadCaseVO> result = new ArrayList<>();
        if (rows != null) {
            for (PmBadCase row : rows) {
                if (row != null) {
                    result.add(toVo(row));
                }
            }
        }
        return result;
    }

    /**
     * 记录 Bad Case（{@code pm:badcase:create}；{@code task_id NOT NULL}、{@code source} 必填）。
     *
     * @param dto 创建参数
     * @return 新建的 Bad Case VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmBadCaseVO create(PmBadCaseCreateDto dto) {
        projectPermissionService.requireCurrentAccountId();
        projectPermissionService.require(dto.projectId(), PmPermissionCodes.BADCASE_CREATE);
        PmBadCase badCase = new PmBadCase();
        badCase.setProjectId(dto.projectId());
        badCase.setTaskId(dto.taskId());
        badCase.setActivityId(dto.activityId());
        badCase.setStandardId(dto.standardId());
        badCase.setContent(dto.content().trim());
        badCase.setLesson(dto.lesson());
        badCase.setSource(dto.source().trim());
        badCase.setCategory(dto.category() == null || dto.category().isBlank() ? null : dto.category().trim());
        badCase.setStatus(dto.status() == null || dto.status().isBlank()
                ? PmStatus.BADCASE_STATUS_OPEN : dto.status().trim());
        badCase.setActorType(dto.actorType() == null || dto.actorType().isBlank()
                ? deriveActorType() : dto.actorType().trim());
        pmBadCaseService.save(badCase);
        PmBadCase saved = reload(badCase.getId());
        return toVo(saved != null ? saved : badCase);
    }

    /**
     * 修改 Bad Case（{@code pm:badcase:update}；带 {@code version}；可改 content/lesson/source/category/status）。
     *
     * @param id  Bad Case ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的 Bad Case VO
     */
    @Transactional(rollbackFor = Exception.class)
    public PmBadCaseVO update(UUID id, PmBadCaseUpdateDto dto) {
        PmBadCase existing = requireBadCase(id);
        projectPermissionService.require(existing.getProjectId(), PmPermissionCodes.BADCASE_UPDATE);
        String category = dto.category() == null || dto.category().isBlank() ? null : dto.category().trim();
        String status = dto.status() == null || dto.status().isBlank()
                ? existing.getStatus() : dto.status().trim();
        boolean updated = UpdateChain.of(PmBadCase.class)
                .set(PM_BAD_CASE.CONTENT, dto.content().trim())
                .set(PM_BAD_CASE.LESSON, dto.lesson())
                .set(PM_BAD_CASE.SOURCE, dto.source().trim())
                .set(PM_BAD_CASE.CATEGORY, category)
                .set(PM_BAD_CASE.STATUS, status)
                .where(PM_BAD_CASE.ID.eq(id))
                .and(PM_BAD_CASE.VERSION.eq(dto.version()))
                .and(PM_BAD_CASE.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        PmBadCase fresh = reload(id);
        return toVo(fresh != null ? fresh : existing);
    }

    /**
     * 逻辑删 Bad Case（{@code pm:badcase:delete}；带 {@code version}；{@code deleted=1, delete_time=毫秒}）。
     *
     * @param id  Bad Case ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(UUID id, DeletePmBadCaseReq req) {
        PmBadCase existing = requireBadCase(id);
        projectPermissionService.require(existing.getProjectId(), PmPermissionCodes.BADCASE_DELETE);
        boolean updated = UpdateChain.of(PmBadCase.class)
                .set(PM_BAD_CASE.DELETED, 1)
                .set(PM_BAD_CASE.DELETE_TIME, System.currentTimeMillis())
                .where(PM_BAD_CASE.ID.eq(id))
                .and(PM_BAD_CASE.VERSION.eq(req.version()))
                .and(PM_BAD_CASE.DELETED.eq(0))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.CONFLICT, PmProjectBizService.CONFLICT_MESSAGE);
        }
        return true;
    }

    // ======================= 内部辅助 =======================

    /** 按 id 加载 Bad Case（受数据权限过滤；不可见/已删 → 404）。 */
    private PmBadCase requireBadCase(UUID id) {
        PmBadCase badCase = id == null ? null
                : pmBadCaseMapper.selectOneByQuery(QueryWrapper.create().where(PM_BAD_CASE.ID.eq(id)));
        if (badCase == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Bad Case 不存在");
        }
        return badCase;
    }

    private PmBadCase reload(UUID id) {
        return pmBadCaseMapper.selectOneByQuery(QueryWrapper.create().where(PM_BAD_CASE.ID.eq(id)));
    }

    /** 记录者身份缺省推导：API Key 认证请求 → agent；web 会话 → user。 */
    private static String deriveActorType() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null && snapshot.apiKey()) {
            return PmStatus.ACTOR_AGENT;
        }
        return PmStatus.ACTOR_USER;
    }

    /** 实体 → VO（响应不暴露 deleted/delete_time）。 */
    static PmBadCaseVO toVo(PmBadCase entity) {
        if (entity == null) {
            return null;
        }
        return new PmBadCaseVO(entity.getId(), entity.getProjectId(), entity.getTaskId(), entity.getActivityId(),
                entity.getContent(), entity.getLesson(), entity.getSource(), entity.getCategory(),
                entity.getStatus(), entity.getStandardId(), entity.getActorType(), entity.getCreated(),
                entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion());
    }
}
