package com.ruanzh.pm.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.annotation.RequirePermission;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.dto.DeletePmProjectReq;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmProjectQueryDto;
import com.ruanzh.pm.entity.dto.PmProjectUpdateDto;
import com.ruanzh.pm.entity.vo.PmProjectBriefVO;
import com.ruanzh.pm.entity.vo.PmProjectOverviewVO;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmProjectOverviewBizService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * PM 项目接口（{@code /api/pm/project}，PM 技术设计 §6.1 / §6.6，6 个端点）。
 *
 * <ul>
 *     <li>{@code POST /api/pm/project}：创建项目（系统域 {@code pm:project:create}）；</li>
 *     <li>{@code GET /api/pm/project}：我的项目列表（分页，项目维度数据权限自动过滤；支持可选 {@code projectId}
 *         筛选，API Key 必传 {@code projectId} 且须具备 {@code pm:project:read}）；</li>
 *     <li>{@code GET /api/pm/project/my-projects}：我的可见项目最小只读列表（不分页、不要求 {@code projectId}，
 *         供 API Key 冷启动与 Web 同口径获取可见项目；数据权限自动过滤，不泄露其他项目）；</li>
 *     <li>{@code GET /api/pm/project/{id}}：项目详情（项目成员 / superAdmin / {@code pm:project:manage}；
 *         API Key 另须具备 {@code pm:project:read}）；</li>
 *     <li>{@code GET /api/pm/project/{projectId}/overview}：项目概览统计（任务状态计数、待验收数、Bad Case 数、
 *         近 7 天完成趋势；状态字典项目级动态读取；API Key 另须具备 {@code pm:project:read}）；</li>
 *     <li>{@code PUT /api/pm/project/{id}}：改项目设置（{@code pm:project:update} 或 {@code pm:project:manage}）；</li>
 *     <li>{@code DELETE /api/pm/project/{id}}：逻辑删项目（<b>仅 owner</b>：{@code role_code=project_owner}，
 *         不含 admin / {@code pm:project:manage}）。</li>
 * </ul>
 *
 * <p>所有端点标注 {@code @RequirePermission}（系统域准入码，web 与 API Key 同一判定口径，
 * 同时构成 API Key 端点白名单）+ {@code @OperationLog}（审计）；所有写接口标注 {@code @Idempotent}
 * （ruan-commons 通用防重，不自建幂等组件）。项目域权限码在 {@link PmProjectBizService} 内按 projectId
 * 动态查（{@code ProjectPermissionService}）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM 项目接口")
@RequestMapping("/api/pm/project")
@RequiredArgsConstructor
public class PmProjectController extends BaseController {

    private final PmProjectBizService pmProjectBizService;
    private final PmProjectOverviewBizService pmProjectOverviewBizService;

    /**
     * 创建项目（同事务写 owner 成员 + 复制全局状态模板）。
     *
     * @param dto 创建参数
     * @return 创建后的项目
     */
    @PostMapping
    @Operation(summary = "创建项目")
    @RequirePermission(PmPermissionCodes.PROJECT_CREATE)
    @OperationLog(module = "项目管理", action = "创建", description = "创建项目（同事务写 owner 成员并复制状态模板）")
    @Idempotent
    public Result<PmProjectVO> create(@Valid @RequestBody @Parameter(description = "创建项目参数") PmProjectCreateDto dto) {
        return success(pmProjectBizService.create(dto));
    }

    /**
     * 我的项目列表（分页，项目维度数据权限自动过滤；API Key 须传 projectId 且具备 pm:project:read）。
     *
     * @param queryDto 查询参数（keyword/pageNum/pageSize/projectId）
     * @return 项目分页
     */
    @GetMapping
    @Operation(summary = "我的项目列表")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "列表", description = "查询我的项目列表（项目维度数据权限自动过滤）")
    public Result<Page<PmProjectVO>> page(@Valid @Parameter(description = "查询参数") PmProjectQueryDto queryDto) {
        return success(pmProjectBizService.page(queryDto));
    }

    /**
     * 我的可见项目（最小只读列表；数据权限自动过滤；API Key 与 Web 登录态同口径）。
     *
     * @return 当前账户可见项目的最小只读列表
     */
    @GetMapping("/my-projects")
    @Operation(summary = "我的可见项目（最小只读）")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "可见项目列表", description = "查询当前账户可见项目最小只读列表（API Key 冷启动）")
    public Result<List<PmProjectBriefVO>> listMyProjects() {
        return success(pmProjectBizService.listMyProjects());
    }

    /**
     * 项目详情（项目成员 / superAdmin / {@code pm:project:manage}）。
     *
     * @param id 项目 ID
     * @return 项目详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "项目详情")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "详情", description = "查询项目详情")
    public Result<PmProjectVO> detail(@PathVariable @Parameter(description = "项目ID") UUID id) {
        return success(pmProjectBizService.detail(id));
    }

    /**
     * 项目概览统计（任务状态计数、待验收数、Bad Case 数、近 7 天完成趋势）。
     *
     * @param projectId 项目 ID
     * @return 概览统计
     */
    @GetMapping("/{projectId}/overview")
    @Operation(summary = "项目概览统计")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "概览统计", description = "查询项目概览统计（任务状态计数、Bad Case 数、近 7 天完成趋势）")
    public Result<PmProjectOverviewVO> overview(@PathVariable @Parameter(description = "项目ID") UUID projectId) {
        return success(pmProjectOverviewBizService.overview(projectId));
    }

    /**
     * 修改项目设置（{@code pm:project:update} 或 {@code pm:project:manage}；请求体必带 version）。
     *
     * @param id  项目 ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的项目
     */
    @PutMapping("/{id}")
    @Operation(summary = "修改项目设置")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "修改", description = "修改项目设置（key/name/description/repoUrl/baseBranch）")
    @Idempotent
    public Result<PmProjectVO> update(@PathVariable @Parameter(description = "项目ID") UUID id,
                                      @Valid @RequestBody @Parameter(description = "修改项目设置参数") PmProjectUpdateDto dto) {
        return success(pmProjectBizService.update(id, dto));
    }

    /**
     * 逻辑删项目（仅 owner：{@code role_code=project_owner}；子表保留不级联；请求体必带 version）。
     *
     * @param id  项目 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除项目")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "删除", description = "逻辑删项目（仅 owner，子表保留不级联）")
    @Idempotent
    public Result<Boolean> delete(@PathVariable @Parameter(description = "项目ID") UUID id,
                                  @Valid @RequestBody @Parameter(description = "删除项目参数") DeletePmProjectReq req) {
        return success(pmProjectBizService.delete(id, req));
    }
}
