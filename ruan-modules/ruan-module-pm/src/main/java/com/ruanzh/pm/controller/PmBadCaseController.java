package com.ruanzh.pm.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.apikey.ApiScope;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmApiScopes;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.dto.DeletePmBadCaseReq;
import com.ruanzh.pm.entity.dto.PmBadCaseCreateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseQueryDto;
import com.ruanzh.pm.entity.dto.PmBadCaseUpdateDto;
import com.ruanzh.pm.entity.vo.PmBadCaseVO;
import com.ruanzh.pm.service.biz.PmBadCaseBizService;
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
 * PM Bad Case 接口（{@code pm_bad_case}，PM 技术设计 §6.5 / §6.6，4 个端点）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/bad-case}：检索（{@code projectId/source/category/status}；含 status=checklist 经验库带入；
 *         项目成员，数据权限自动过滤）；</li>
 *     <li>{@code POST /api/pm/bad-case}：记录（{@code pm:badcase:create}；task_id NOT NULL、source 必填）；</li>
 *     <li>{@code PUT /api/pm/bad-case/{id}}：修改（{@code pm:badcase:update}；带 version）；</li>
 *     <li>{@code DELETE /api/pm/bad-case/{id}}：逻辑删（{@code pm:badcase:delete}；带 version）。</li>
 * </ul>
 *
 * <p>所有端点同时标注 {@code @ApiScope} + {@code @ApiKeyPermission} + {@code @OperationLog}；
 * 写接口标注 {@code @Idempotent}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM Bad Case 接口")
@RequestMapping("/api/pm/bad-case")
@RequiredArgsConstructor
public class PmBadCaseController extends BaseController {

    private final PmBadCaseBizService pmBadCaseBizService;

    /**
     * 检索 Bad Case（按项目维度数据权限自动过滤；筛选项 projectId/source/category/status）。
     *
     * @param queryDto 检索条件
     * @return Bad Case 列表
     */
    @GetMapping
    @Operation(summary = "检索 Bad Case")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "Bad Case 检索", description = "检索 Bad Case（projectId/source/category/status；含经验库 checklist）")
    public Result<List<PmBadCaseVO>> search(@Valid @Parameter(description = "检索条件") PmBadCaseQueryDto queryDto) {
        return success(pmBadCaseBizService.search(queryDto));
    }

    /**
     * 记录 Bad Case（{@code pm:badcase:create}；task_id NOT NULL、source 必填）。
     *
     * @param dto 创建参数
     * @return 新建的 Bad Case
     */
    @PostMapping
    @Operation(summary = "记录 Bad Case")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "记录 Bad Case", description = "记录 Bad Case（task_id 必填、source 必填）")
    @Idempotent
    public Result<PmBadCaseVO> create(@Valid @RequestBody @Parameter(description = "记录 Bad Case 参数") PmBadCaseCreateDto dto) {
        return success(pmBadCaseBizService.create(dto));
    }

    /**
     * 修改 Bad Case（{@code pm:badcase:update}；带 version）。
     *
     * @param id  Bad Case ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的 Bad Case
     */
    @PutMapping("/{id}")
    @Operation(summary = "修改 Bad Case")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "修改 Bad Case", description = "修改 Bad Case（带 version；可改 content/lesson/source/category/status）")
    @Idempotent
    public Result<PmBadCaseVO> update(@PathVariable @Parameter(description = "Bad Case ID") UUID id,
                                      @Valid @RequestBody @Parameter(description = "修改 Bad Case 参数") PmBadCaseUpdateDto dto) {
        return success(pmBadCaseBizService.update(id, dto));
    }

    /**
     * 逻辑删 Bad Case（{@code pm:badcase:delete}；带 version）。
     *
     * @param id  Bad Case ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除 Bad Case")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "删除 Bad Case", description = "逻辑删 Bad Case（带 version）")
    @Idempotent
    public Result<Boolean> delete(@PathVariable @Parameter(description = "Bad Case ID") UUID id,
                                  @Valid @RequestBody @Parameter(description = "删除 Bad Case 参数") DeletePmBadCaseReq req) {
        return success(pmBadCaseBizService.delete(id, req));
    }
}
