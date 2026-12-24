package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * 转让项目 owner 请求体（{@code PUT /api/pm/project/{projectId}/owner}，owner 专属）。
 *
 * <p>事务内 {@code SELECT ... FOR UPDATE} 锁 {@code pm_project} 行，旧 owner→admin、新 owner→owner
 * 原子完成（新 owner 必须是当前项目成员，不能是当前 owner 自己）。</p>
 *
 * @param version           乐观锁版本（必填；项目 version，命中不符 → 409）
 * @param newOwnerAccountId 新 owner 的账户 ID（sys_account.id，须为当前项目成员）
 * @author ruanzh
 * @since 1.0
 */
public record PmProjectOwnerTransferDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本（项目 version）")
        Long version,
        @NotNull(message = "新负责人账户ID不能为空")
        @Schema(description = "新 owner 的账户ID（须为当前项目成员）")
        UUID newOwnerAccountId) {
}
