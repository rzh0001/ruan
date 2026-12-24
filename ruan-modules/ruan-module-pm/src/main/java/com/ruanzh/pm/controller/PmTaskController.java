package com.ruanzh.pm.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.apikey.ApiScope;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmApiScopes;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.dto.DeletePmTaskReq;
import com.ruanzh.pm.entity.dto.PmTaskActivityQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskActivityVO;
import com.ruanzh.pm.entity.vo.PmTaskContextVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.entity.vo.PmTaskVO;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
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

import java.util.UUID;

/**
 * PM 任务/活动接口（PM 技术设计 §4.1–4.7 / §6.6，10 个端点）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/task/{id}}：任务本体视图（task + standards 含 cases + 项目/计划基础信息；项目成员）；</li>
 *     <li>{@code GET /api/pm/task}：任务列表（筛选项可空，分页；数据权限自动过滤）；</li>
 *     <li>{@code POST /api/pm/task}：创建任务（{@code pm:task:create}；默认 backlog；num 事务计数器）；</li>
 *     <li>{@code PUT /api/pm/task/{id}}：普通更新（{@code pm:task:edit}；带 version）；</li>
 *     <li>{@code DELETE /api/pm/task/{id}}：逻辑删（{@code pm:task:delete}；带 version；写活动）；</li>
 *     <li>{@code GET /api/pm/task/{id}/context}：Agent 上下文包（与详情同一装配器 + 最近50条活动 + 附件 + BadCase）；</li>
 *     <li>{@code GET /api/pm/task/{id}/activities}：完整活动历史分页；</li>
 *     <li>{@code POST /api/pm/task/{id}/comments}：评论（{@code pm:task:comment}）；</li>
 *     <li>{@code PUT /api/pm/task/{id}/status}：改状态（{@code pm:task:edit}；带 version；状态自由编辑）；</li>
 *     <li>{@code POST /api/pm/task/{id}/comments-with-status}：评论+状态/标准（{@code pm:task:comment}/{@code pm:task:edit}/{@code pm:task:verify}）。</li>
 * </ul>
 *
 * <p>所有端点同时标注 {@code @ApiScope} + {@code @ApiKeyPermission}（系统域准入码）+ {@code @OperationLog}；
 * 写接口标注 {@code @Idempotent}。项目域权限码在 BizService 内按 projectId 动态查。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM 任务与活动接口")
@RequestMapping("/api/pm")
@RequiredArgsConstructor
public class PmTaskController extends BaseController {

    private final PmTaskBizService pmTaskBizService;
    private final PmTaskActivityBizService pmTaskActivityBizService;

    /**
     * 任务列表（筛选项全部可空；不传 projectId 按项目数据权限过滤到「我参与的所有项目」）。
     *
     * @param queryDto 查询参数
     * @return 任务分页
     */
    @GetMapping("/task")
    @Operation(summary = "任务列表")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "任务列表", description = "分页查询任务列表（按项目数据权限自动过滤）")
    public Result<Page<PmTaskVO>> page(@Valid @Parameter(description = "任务查询参数") PmTaskQueryDto queryDto) {
        return success(pmTaskBizService.page(queryDto));
    }

    /**
     * 任务本体视图（轻量：任务 + 验收标准含案例 + 项目/计划基础信息）。
     *
     * @param id 任务 ID
     * @return 任务本体视图
     */
    @GetMapping("/task/{id}")
    @Operation(summary = "任务详情")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "任务详情", description = "查询任务本体视图（task + standards + 项目/计划基础信息）")
    public Result<PmTaskDetailVO> detail(@PathVariable @Parameter(description = "任务ID") UUID id) {
        return success(pmTaskBizService.detail(id));
    }

    /**
     * 创建任务（默认 backlog；num 由 pm_project.num_seq 事务计数器分配；同事务写标准/案例与 system 活动）。
     *
     * @param dto 创建参数
     * @return 创建后的任务
     */
    @PostMapping("/task")
    @Operation(summary = "创建任务")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "创建任务", description = "创建任务（带初始验收标准/案例；num 事务计数器分配）")
    @Idempotent
    public Result<PmTaskVO> create(@Valid @RequestBody @Parameter(description = "创建任务参数") PmTaskCreateDto dto) {
        return success(pmTaskBizService.create(dto));
    }

    /**
     * 普通更新任务（可改 title/description/type/priority/status/assigneeId/parentId/planId/estimate；带 version）。
     *
     * @param id  任务 ID
     * @param dto 更新参数（version 必填）
     * @return 更新后的任务
     */
    @PutMapping("/task/{id}")
    @Operation(summary = "更新任务")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "更新任务", description = "更新任务（带 version；写 edit 活动 metadata 记字段 diff）")
    @Idempotent
    public Result<PmTaskVO> update(@PathVariable @Parameter(description = "任务ID") UUID id,
                                   @Valid @RequestBody @Parameter(description = "更新任务参数") PmTaskUpdateDto dto) {
        return success(pmTaskBizService.update(id, dto));
    }

    /**
     * 逻辑删任务（带 version；活动流保留；子任务不级联删）。
     *
     * @param id  任务 ID
     * @param req 删除参数（version 必填）
     * @return true
     */
    @DeleteMapping("/task/{id}")
    @Operation(summary = "删除任务")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "删除任务", description = "逻辑删任务（带 version；写删除活动；子任务不级联）")
    @Idempotent
    public Result<Boolean> delete(@PathVariable @Parameter(description = "任务ID") UUID id,
                                  @Valid @RequestBody @Parameter(description = "删除任务参数") DeletePmTaskReq req) {
        return success(pmTaskBizService.delete(id, req));
    }

    /**
     * Agent 一次性上下文包（与详情复用同一装配器 + 最近 50 条活动 + 附件 + badCases + checklistBadCases）。
     *
     * @param id 任务 ID
     * @return 任务上下文包
     */
    @GetMapping("/task/{id}/context")
    @Operation(summary = "任务上下文包（Agent）")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "任务上下文", description = "查询 Agent 任务上下文包（与详情同一装配器 + 活动/附件/BadCase）")
    public Result<PmTaskContextVO> context(@PathVariable @Parameter(description = "任务ID") UUID id) {
        return success(pmTaskBizService.context(id));
    }

    /**
     * 完整活动历史分页（按 created 倒序）。
     *
     * @param id       任务 ID
     * @param queryDto 分页参数
     * @return 活动分页
     */
    @GetMapping("/task/{id}/activities")
    @Operation(summary = "任务活动历史分页")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "活动历史", description = "分页查询任务完整活动历史")
    public Result<Page<PmTaskActivityVO>> activities(@PathVariable @Parameter(description = "任务ID") UUID id,
                                                     @Valid @Parameter(description = "活动分页参数") PmTaskActivityQueryDto queryDto) {
        return success(pmTaskActivityBizService.pageActivities(id, queryDto));
    }

    /**
     * 评论（note 或 attachmentIds 至少一项非空；生成 operation=comment 活动；附件挂 owner_type=activity）。
     *
     * @param id  任务 ID
     * @param dto 评论参数
     * @return 新建的活动
     */
    @PostMapping("/task/{id}/comments")
    @Operation(summary = "评论任务")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "评论", description = "评论任务（operation=comment 活动；附件挂到活动）")
    @Idempotent
    public Result<PmTaskActivityVO> comment(@PathVariable @Parameter(description = "任务ID") UUID id,
                                            @Valid @RequestBody @Parameter(description = "评论参数") PmTaskCommentCreateDto dto) {
        return success(pmTaskActivityBizService.comment(id, dto));
    }

    /**
     * 改状态（仅改状态；校验生效状态集合 + 项目角色权限 + version；状态自由编辑、无流程控制/无 DoD）。
     *
     * @param id  任务 ID
     * @param dto 改状态参数（status、version 必填）
     * @return 更新后的任务
     */
    @PutMapping("/task/{id}/status")
    @Operation(summary = "改任务状态")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "改状态", description = "改任务状态（生效状态集合校验 + version；写 edit 活动）")
    @Idempotent
    public Result<PmTaskVO> changeStatus(@PathVariable @Parameter(description = "任务ID") UUID id,
                                         @Valid @RequestBody @Parameter(description = "改状态参数") PmTaskStatusUpdateDto dto) {
        return success(pmTaskBizService.changeStatus(id, dto));
    }

    /**
     * 评论+状态/标准（一步：评论 + 可选改状态 + 可选勾选验收标准 + 可选证据；同一事务，0 行 → 409）。
     *
     * @param id  任务 ID
     * @param dto 组合参数
     * @return 更新后的任务本体视图
     */
    @PostMapping("/task/{id}/comments-with-status")
    @Operation(summary = "评论+状态/标准")
    @ApiScope(PmApiScopes.WRITE)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "评论+状态/标准", description = "评论+改状态+勾选验收标准+验收证据（同一事务）")
    @Idempotent
    public Result<PmTaskDetailVO> commentWithStatus(@PathVariable @Parameter(description = "任务ID") UUID id,
                                                    @Valid @RequestBody @Parameter(description = "评论+状态/标准参数")
                                                    PmTaskCommentWithStatusDto dto) {
        return success(pmTaskBizService.commentWithStatus(id, dto));
    }
}
