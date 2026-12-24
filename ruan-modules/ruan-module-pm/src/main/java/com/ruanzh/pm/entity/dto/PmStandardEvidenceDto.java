package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * 验收证据项（{@code evidence[]}，PM 技术设计 §4.6）：把文件挂到具体验收标准
 * （{@code pm_task_attachment.owner_type=standard, owner_id=standardId}）。
 *
 * @param standardId 所属验收标准 ID（必填，须属于该任务）
 * @param fileId     文件 ID（{@code sys_file.id}，必填）
 * @author ruanzh
 * @since 1.0
 */
public record PmStandardEvidenceDto(
        @NotNull(message = "验收标准ID不能为空")
        @Schema(description = "验收标准ID")
        UUID standardId,
        @NotNull(message = "证据文件ID不能为空")
        @Schema(description = "文件ID（sys_file.id）")
        UUID fileId) {
}
