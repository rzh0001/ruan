package com.ruanzh.pm.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.apikey.ApiScope;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmApiScopes;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.dto.DeletePmTaskStateReq;
import com.ruanzh.pm.entity.dto.PmTaskStateCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStateUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskStateVO;
import com.ruanzh.pm.service.biz.PmTaskStateBizService;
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
 * PM 任务状态字典接口（{@code pm_task_state}，PM 技术设计 §6.4 / §6.6，4 个端点）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/project/{projectId}/statuses}：生效状态列表（全局模板 + 项目覆盖，
 *         同名 code 项目覆盖行替换全局模板；项目成员）；</li>
 *     <li>{@code POST /api/pm/project/{projectId}/statuses}：项目新增/覆盖状态
 *         （{@code pm:project:update} 或 {@code pm:project:manage}）；</li>
 *     <li>{@code PUT /api/pm/task-state/{id}}：改项目覆盖状态（带 version，不可改全局内置态）；</li>
 *     <li>{@code DELETE /api/pm/task-state/{id}}：删项目覆盖状态（带 version，不可删全局内置态，删后回退全局）。</li>
 * </ul>
 *
 * <p>所有端点同时标注 {@code @ApiScope} + {@code @ApiKeyPermission} + {@code @OperationLog}；
 * 写接口标注 {@code @Idempotent}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM 任务状态字典接口")
@RequestMapping("/api/pm")
@RequiredArgsConstructor
public class PmTaskStateController extends BaseController {

    private final PmTaskStateBizService pmTaskStateBizService;

    /**
     * 项目生效状态列表（全局模板 + 项目覆盖；项目成员）。
     *
     * @param projectId 项目 ID
     * @return 生效状态列表
     */
    @GetMapping("/project/{projectId}/statuses")
    @Operation(summary = "项目生效状态列表")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "状态列表", description = "查询项目生效状态列表（全局模板 + 项目覆盖）")
    public Result<List<PmTaskStateVO>> list(@PathVariable @Parameter(description = "项目ID") UUID projectId) {
        return success(pmTaskStateBizService.listEffective(projectId));
    }

    /**
     * 项目新增/覆盖状态（{@code pm:project:update} 或 {@code pm:project:manage}）。
     *
     * @param projectId 项目 ID
     * @param dto       新增/覆盖参数
     * @return 新建的项目覆盖状态
     */
    @PostMapping("/project/{projectId}/statuses")
    @Operation(summary = "项目新增/覆盖状态")
    @ApiScope(PmApiScopes.ADMIN)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "新增状态", description = "项目新增/覆盖任务状态（同名 code 覆盖全局模板）")
    @Idempotent
    public Result<PmTaskStateVO> create(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                        @Valid @RequestBody @Parameter(description = "新增/覆盖状态参数") PmTaskStateCreateDto dto) {
        return success(pmTaskStateBizService.createOverride(projectId, dto));
    }

    /**
     * 修改项目覆盖状态（带 version，不可改全局内置态）。
     *
     * @param id  状态 ID
     * @param dto 修改参数（version 必填）
     * @return 修改后的状态
     */
    @PutMapping("/task-state/{id}")
    @Operation(summary = "修改项目覆盖状态")
    @ApiScope(PmApiScopes.ADMIN)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "修改状态", description = "修改项目覆盖状态（带 version；不可改全局内置态）")
    @Idempotent
    public Result<PmTaskStateVO> update(@PathVariable @Parameter(description = "状态ID") UUID id,
                                       @Valid @RequestBody @Parameter(description = "修改状态参数") PmTaskStateUpdateDto dto) {
        return success(pmTaskStateBizService.update(id, dto));
    }

    /**
     * 删除项目覆盖状态（带 version，不可删全局内置态；删后回退全局同名态）。
     *
     * @param id  状态 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @DeleteMapping("/task-state/{id}")
    @Operation(summary = "删除项目覆盖状态")
    @ApiScope(PmApiScopes.ADMIN)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "删除状态", description = "删除项目覆盖状态（带 version；不可删全局内置态；删后回退全局）")
    @Idempotent
    public Result<Boolean> delete(@PathVariable @Parameter(description = "状态ID") UUID id,
                                  @Valid @RequestBody @Parameter(description = "删除状态参数") DeletePmTaskStateReq req) {
        return success(pmTaskStateBizService.delete(id, req));
    }
}
