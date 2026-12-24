package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * 审批/同意加入申请或邀请请求体（{@code PUT /api/pm/join-request/{id}/decision}）。
 *
 * <p>按记录 {@code type} 判权：</p>
 * <ul>
 *     <li>{@code apply}：项目域 {@code pm:member:approve}（admin/owner 审批）；可通过 {@code targetRoleId}
 *         改授 admin（必须是 scope=project、status=1、非 owner 的项目角色）；通过后写 {@code pm_project_member}；</li>
 *     <li>{@code invite}：由被邀请人（record.accountId=当前账户）同意；仅允许改 {@code status/handled_by/handled_at}
 *         （不可指定/修改 {@code targetRoleId}），通过后按邀请的 target_role_id 写成员。</li>
 * </ul>
 *
 * @param version      乐观锁版本（必填）
 * @param status       决定：approved|rejected（expired 由系统懒判定置位，不可由请求指定）
 * @param targetRoleId 可选（仅 apply 可传）：期望授予的项目角色 ID；不传则授予默认 project_member
 * @author ruanzh
 * @since 1.0
 */
public record PmJoinRequestDecisionDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
        @NotNull(message = "审批结果不能为空")
        @Pattern(regexp = PmStatus.JOIN_DECISION_STATUS_REGEX,
                message = "审批结果只能是 approved 或 rejected")
        @Schema(description = "审批结果：approved|rejected")
        String status,
        @Schema(description = "可选（仅 apply）：授予的项目角色ID；不传默认 project_member")
        UUID targetRoleId) {
}
