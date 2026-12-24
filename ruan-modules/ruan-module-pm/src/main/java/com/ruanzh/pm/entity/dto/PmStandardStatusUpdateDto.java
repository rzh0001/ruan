package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * 验收标准状态更新项（{@code standards[]}，PM 技术设计 §4.6）：{@code pending|passed|failed}，
 * 无 DoD 门禁；带 {@code version}（命中 0 行 → 409）。
 *
 * @param id      验收标准 ID（必填，须属于该任务）
 * @param status  验收状态：pending|passed|failed（必填）
 * @param version 验收标准乐观锁版本（必填）
 * @author ruanzh
 * @since 1.0
 */
public record PmStandardStatusUpdateDto(
        @NotNull(message = "验收标准ID不能为空")
        @Schema(description = "验收标准ID")
        UUID id,
        @NotBlank(message = "验收标准状态不能为空")
        @Pattern(regexp = PmStatus.STANDARD_STATUS_REGEX, message = "验收状态只能是 pending、passed 或 failed")
        @Schema(description = "验收状态：pending|passed|failed")
        String status,
        @NotNull(message = "版本号不能为空")
        @Schema(description = "验收标准乐观锁版本")
        Long version) {
}
