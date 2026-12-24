package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 邀请加入项目请求体（{@code POST /api/pm/project/{projectId}/invites}，项目域 {@code pm:member:invite}）。
 *
 * <p>固定 {@code type=invite}；{@code targetRoleId} 必填：必须是 {@code scope=project} 且 {@code status=1}
 * 的非 owner 项目角色（不可邀请为 project_owner——owner 只能经「转让 owner」变更）；{@code expiresAt} 必填。</p>
 *
 * @param accountId    被邀请账户 ID（sys_account.id）
 * @param targetRoleId 目标项目角色 ID（scope=project，不可为 project_owner）
 * @param expiresAt    邀请过期时间（必填，yyyy-MM-dd HH:mm:ss）
 * @param message      邀请附言（可空）
 * @author ruanzh
 * @since 1.0
 */
public record PmInviteCreateDto(
        @NotNull(message = "被邀请账户ID不能为空")
        @Schema(description = "被邀请账户ID")
        UUID accountId,
        @NotNull(message = "目标角色ID不能为空")
        @Schema(description = "目标项目角色ID（scope=project，不可为 project_owner）")
        UUID targetRoleId,
        @NotNull(message = "过期时间不能为空")
        @Schema(description = "邀请过期时间（yyyy-MM-dd HH:mm:ss）")
        LocalDateTime expiresAt,
        @Size(max = 500, message = "邀请附言长度不能超过 500")
        @Schema(description = "邀请附言")
        String message) {
}
