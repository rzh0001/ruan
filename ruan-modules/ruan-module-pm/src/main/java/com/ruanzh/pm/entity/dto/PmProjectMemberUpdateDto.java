package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * 修改项目成员角色请求体（{@code PUT /api/pm/project/{projectId}/members/{memberId}}，项目域
 * {@code pm:member:update}）。
 *
 * <p>改角色规则：admin 不可动 owner；任何人不能给自己改角色/升权；新角色必须为 {@code scope=project} 且
 * {@code status=1} 的项目角色且非 {@code project_owner}（owner 只能经「转让 owner」变更）。</p>
 *
 * @param version 乐观锁版本（必填；命中 0 行 → 409）
 * @param roleId  新项目角色 sys_role.id（scope=project，不能是 project_owner）
 * @author ruanzh
 * @since 1.0
 */
public record PmProjectMemberUpdateDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
        @NotNull(message = "角色ID不能为空")
        @Schema(description = "新项目角色ID（sys_role.id，scope=project）")
        UUID roleId) {
}
