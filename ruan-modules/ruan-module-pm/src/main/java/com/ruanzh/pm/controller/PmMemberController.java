package com.ruanzh.pm.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.dto.DeletePmProjectMemberReq;
import com.ruanzh.pm.entity.dto.PmInviteCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestDecisionDto;
import com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto;
import com.ruanzh.pm.entity.vo.PmInviteCandidateVO;
import com.ruanzh.pm.entity.vo.PmProjectMemberManageVO;
import com.ruanzh.pm.entity.vo.PmProjectMemberVO;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.service.biz.PmProjectMemberBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberManageBizService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * PM 成员与加入申请/邀请接口（PM 技术设计 §6.3 / §6.6，9 个端点；<b>不提供直接加成员接口</b>）。
 *
 * <ul>
 *     <li>{@code GET /api/pm/project/{projectId}/members}：成员列表（项目成员）；</li>
 *     <li>{@code PUT /api/pm/project/{projectId}/members/{memberId}}：改角色（{@code pm:member:update} + version）；</li>
 *     <li>{@code DELETE /api/pm/project/{projectId}/members/{memberId}}：移出成员（{@code pm:member:remove} + version）；</li>
 *     <li>{@code PUT /api/pm/project/{projectId}/owner}：转让 owner（owner 专属；version；FOR UPDATE）；</li>
 *     <li>{@code POST /api/pm/project/{projectId}/join-requests}：申请加入（固定 type=apply、account=当前账户；非成员可调用）；</li>
 *     <li>{@code POST /api/pm/project/{projectId}/invites}：邀请加入（{@code pm:member:invite}；target_role_id 非 owner、expires_at 必填）；</li>
 *     <li>{@code GET /api/pm/project/{projectId}/invite-candidates}：邀请候选人搜索（{@code pm:member:invite}；按姓名/登录名模糊匹配）；</li>
 *     <li>{@code GET /api/pm/project/{projectId}/join-requests}：申请/邀请列表（项目成员看全部；非成员仅见自己的记录）；</li>
 *     <li>{@code PUT /api/pm/join-request/{id}/decision}：审批/同意（按 type 判权；version）。</li>
 * </ul>
 *
 * <p>所有端点同时标注 {@code @RequirePermission} + {@code @RequirePermission} + {@code @OperationLog}；写接口标注
 * {@code @Idempotent}；项目域权限码在 BizService 内按 projectId 动态查（{@code ProjectPermissionService}）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM 成员与申请邀请接口")
@RequestMapping("/api/pm")
@RequiredArgsConstructor
public class PmMemberController extends BaseController {

    private final PmProjectMemberBizService pmProjectMemberBizService;
    private final PmProjectMemberManageBizService pmProjectMemberManageBizService;

    /**
     * 项目成员列表（项目成员可读）。
     *
     * @param projectId 项目 ID
     * @return 成员列表
     */
    @GetMapping("/project/{projectId}/members")
    @Operation(summary = "项目成员列表")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "成员列表", description = "查询项目成员列表")
    public Result<List<PmProjectMemberVO>> listMembers(@PathVariable @Parameter(description = "项目ID") UUID projectId) {
        return success(pmProjectMemberBizService.listMembers(projectId));
    }

    /**
     * 修改项目成员角色（{@code pm:member:update}；带 version；admin 不可动 owner、不能给自己改角色）。
     *
     * @param projectId 项目 ID
     * @param memberId  成员记录 ID
     * @param dto       更新参数（version、roleId 必填）
     * @return 更新后的成员
     */
    @PutMapping("/project/{projectId}/members/{memberId}")
    @Operation(summary = "修改成员角色")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "改成员角色", description = "修改项目成员角色（带 version；admin 不可动 owner）")
    @Idempotent
    public Result<PmProjectMemberVO> updateMemberRole(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                                      @PathVariable @Parameter(description = "成员记录ID") UUID memberId,
                                                      @Valid @RequestBody @Parameter(description = "修改成员角色参数") PmProjectMemberUpdateDto dto) {
        return success(pmProjectMemberBizService.updateRole(projectId, memberId, dto));
    }

    /**
     * 移出项目成员（{@code pm:member:remove}；带 version；owner 不可移除）。
     *
     * @param projectId 项目 ID
     * @param memberId  成员记录 ID
     * @param req       删除参数（version 必填）
     * @return true
     */
    @DeleteMapping("/project/{projectId}/members/{memberId}")
    @Operation(summary = "移出项目成员")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "移出成员", description = "移出项目成员（带 version；逻辑删；owner 不可移除）")
    @Idempotent
    public Result<Boolean> removeMember(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                        @PathVariable @Parameter(description = "成员记录ID") UUID memberId,
                                        @Valid @RequestBody @Parameter(description = "移出成员参数") DeletePmProjectMemberReq req) {
        return success(pmProjectMemberBizService.removeMember(projectId, memberId, req));
    }

    /**
     * 转让 owner（owner 专属；带 version；事务内 FOR UPDATE；旧 owner→admin、新 owner→owner）。
     *
     * @param projectId 项目 ID
     * @param dto       转让参数（version、newOwnerAccountId 必填）
     * @return 转让后的项目
     */
    @PutMapping("/project/{projectId}/owner")
    @Operation(summary = "转让项目负责人")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "转让负责人", description = "转让项目 owner（仅 owner；FOR UPDATE 原子完成）")
    @Idempotent
    public Result<PmProjectVO> transferOwner(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                             @Valid @RequestBody @Parameter(description = "转让 owner 参数") PmProjectOwnerTransferDto dto) {
        return success(pmProjectMemberBizService.transferOwner(projectId, dto));
    }

    /**
     * 申请加入项目（固定 type=apply、account=当前账户；非成员可调用）。
     *
     * @param projectId 项目 ID
     * @param dto       申请参数（可空，仅 message）
     * @return 新建的申请记录
     */
    @PostMapping("/project/{projectId}/join-requests")
    @Operation(summary = "申请加入项目")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "申请加入", description = "申请加入项目（type=apply，account=当前账户）")
    @Idempotent
    public Result<PmProjectMemberManageVO> apply(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                                 @Valid @RequestBody(required = false) @Parameter(description = "申请加入参数") PmJoinRequestCreateDto dto) {
        return success(pmProjectMemberManageBizService.apply(projectId, dto));
    }

    /**
     * 邀请加入项目（{@code pm:member:invite}；target_role_id 非 owner、expires_at 必填）。
     *
     * @param projectId 项目 ID
     * @param dto       邀请参数
     * @return 新建的邀请记录
     */
    @PostMapping("/project/{projectId}/invites")
    @Operation(summary = "邀请加入项目")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "邀请加入", description = "邀请账户加入项目（type=invite，target_role_id 非 owner）")
    @Idempotent
    public Result<PmProjectMemberManageVO> invite(@PathVariable @Parameter(description = "项目ID") UUID projectId,
                                                  @Valid @RequestBody @Parameter(description = "邀请加入参数") PmInviteCreateDto dto) {
        return success(pmProjectMemberManageBizService.invite(projectId, dto));
    }

    /**
     * 邀请候选人搜索（{@code pm:member:invite}；按姓名/登录名模糊匹配，排除现有成员与待处理记录）。
     *
     * @param projectId 项目 ID
     * @param keyword   搜索关键字
     * @return 候选人列表（账户 ID、展示名、登录名）
     */
    @GetMapping("/project/{projectId}/invite-candidates")
    @Operation(summary = "邀请候选人搜索")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "邀请候选人搜索", description = "按姓名/登录名搜索可邀请账户（pm:member:invite）")
    public Result<List<PmInviteCandidateVO>> inviteCandidates(
            @PathVariable @Parameter(description = "项目ID") UUID projectId,
            @RequestParam(required = false) @Parameter(description = "姓名或登录名关键字") String keyword) {
        return success(pmProjectMemberManageBizService.searchInviteCandidates(projectId, keyword));
    }

    /**
     * 申请/邀请列表（项目成员看全部；非成员仅见自己的记录）。
     *
     * @param projectId 项目 ID
     * @return 申请/邀请列表
     */
    @GetMapping("/project/{projectId}/join-requests")
    @Operation(summary = "申请/邀请列表")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "申请邀请列表", description = "查询项目申请/邀请列表（成员看全部，非成员见自己）")
    public Result<List<PmProjectMemberManageVO>> listJoinRequests(@PathVariable @Parameter(description = "项目ID") UUID projectId) {
        return success(pmProjectMemberManageBizService.list(projectId));
    }

    /**
     * 审批/同意加入申请或邀请（按 type 判权；带 version）。
     *
     * @param id  申请/邀请记录 ID
     * @param dto 决定参数（version、status 必填；targetRoleId 仅 apply 可传）
     * @return 更新后的记录
     */
    @PutMapping("/join-request/{id}/decision")
    @Operation(summary = "审批/同意申请或邀请")
    @RequirePermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "审批加入", description = "审批/同意加入申请或邀请（apply 由 admin/owner 审批；invite 由被邀请人同意）")
    @Idempotent
    public Result<PmProjectMemberManageVO> decide(@PathVariable @Parameter(description = "申请/邀请记录ID") UUID id,
                                                  @Valid @RequestBody @Parameter(description = "审批决定参数") PmJoinRequestDecisionDto dto) {
        return success(pmProjectMemberManageBizService.decide(id, dto));
    }
}
