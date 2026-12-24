package com.ruanzh.pm.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.apikey.ApiScope;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmApiScopes;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.dto.DeletePmPlanReq;
import com.ruanzh.pm.entity.dto.PmPlanCreateDto;
import com.ruanzh.pm.entity.dto.PmPlanUpdateDto;
import com.ruanzh.pm.entity.vo.PmPlanVO;
import com.ruanzh.pm.service.biz.PmPlanBizService;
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
 * PM 计划接口（{@code pm_plan}，PM 技术设计 §6.2 / §6.6，4 个端点）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/project/{projectId}/plans}：计划列表（项目成员）；</li>
 *     <li>{@code POST /api/pm/project/{projectId}/plans}：新建计划（项目域 {@code pm:plan:create}）；</li>
 *     <li>{@code PUT /api/pm/plan/{id}}：改计划（{@code pm:plan:update} + version）；</li>
 *     <li>{@code DELETE /api/pm/plan/{id}}：逻辑删计划（{@code pm:plan:delete} + version）。</li>
 * </ul>
 *
 * <p>所有端点同时标注 {@code @ApiScope} + {@code @ApiKeyPermission} + {@code @OperationLog}；
 * 写接口标注 {@code @Idempotent}；项目域权限码在 {@link PmPlanBizService} 按 projectId 动态查。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM 计划接口")
@RequestMapping("/api/pm")
@RequiredArgsConstructor
public class PmPlanController extends BaseController {

    private final PmPlanBizService pmPlanBizService;

    /**
     * 项目计划列表（项目成员可读；项目维度数据权限自动过滤）。
     *
     * @param projectId 项目 ID
     * @return 计划列表
     */
    @GetMapping("/project/{projectId}/plans")
    @Operation(summary = "项目计划列表")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "计划列表", description = "查询项目计划列表")
    public Result<List<PmPlanVO>> list(@PathVariable @Parameter(description = "项目ID") UUID projectId) {
        return success(pmPlanBizService.list(projectId));
    }

    /**
     * 新建计划（{@code pm:plan:create}）。
     *
     * @param projectId 项目 ID
     * @param dto       创建参数
     * @return 新建计划
     */
    @PostMapping("/project/{projectId}/plans")
    @Operation(summary = "新建计划")
    @ApiScope(PmApiScopes.ADMIN)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "新建计划", description = "在项目下新建计划/排期")
    @Idempotent
    public Result<PmPlanVO> create(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                   @Valid @RequestBody @Parameter(description = "新建计划参数") PmPlanCreateDto dto) {
        return success(pmPlanBizService.create(projectId, dto));
    }

    /**
     * 修改计划（{@code pm:plan:update}；请求体必带 version）。
     *
     * @param id  计划 ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的计划
     */
    @PutMapping("/plan/{id}")
    @Operation(summary = "修改计划")
    @ApiScope(PmApiScopes.ADMIN)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "修改计划", description = "修改计划/排期（带 version 乐观锁）")
    @Idempotent
    public Result<PmPlanVO> update(@PathVariable @Parameter(description = "计划ID") UUID id,
                                  @Valid @RequestBody @Parameter(description = "修改计划参数") PmPlanUpdateDto dto) {
        return success(pmPlanBizService.update(id, dto));
    }

    /**
     * 逻辑删计划（{@code pm:plan:delete}；请求体必带 version）。
     *
     * @param id  计划 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @DeleteMapping("/plan/{id}")
    @Operation(summary = "删除计划")
    @ApiScope(PmApiScopes.ADMIN)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "删除计划", description = "逻辑删计划/排期（带 version 乐观锁）")
    @Idempotent
    public Result<Boolean> delete(@PathVariable @Parameter(description = "计划ID") UUID id,
                                  @Valid @RequestBody @Parameter(description = "删除计划参数") DeletePmPlanReq req) {
        return success(pmPlanBizService.delete(id, req));
    }
}
