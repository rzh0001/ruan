package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * 修改计划请求体（{@code PUT /api/pm/plan/{id}}，项目域 {@code pm:plan:update}）。
 *
 * <p>整体更新语义：{@code name/goal/startDate/endDate/status} 以请求体为准（可空字段未传即置空，
 * {@code status} 未传时保持原值）；{@code projectId} 不可改；{@code version} 必填乐观锁版本
 * （命中 0 行 → 409「数据已被其他用户修改，请刷新后重试」）。</p>
 *
 * @param version   乐观锁版本（必填）
 * @param name      计划名称
 * @param goal      计划目标（可空）
 * @param startDate 计划开始日期（可空）
 * @param endDate   计划结束日期（可空）
 * @param status    状态 {@code planned|active|closed}（可空，不传保持原值）
 * @author ruanzh
 * @since 1.0
 */
public record PmPlanUpdateDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
        @NotBlank(message = "计划名称不能为空")
        @Size(max = 100, message = "计划名称长度不能超过 100")
        @Schema(description = "计划名称")
        String name,
        @Size(max = 500, message = "计划目标长度不能超过 500")
        @Schema(description = "计划目标")
        String goal,
        @Schema(description = "计划开始日期（yyyy-MM-dd）")
        LocalDate startDate,
        @Schema(description = "计划结束日期（yyyy-MM-dd）")
        LocalDate endDate,
        @Pattern(regexp = PmStatus.PLAN_STATUS_REGEX, message = "计划状态只能是 planned、active 或 closed")
        @Schema(description = "状态：planned|active|closed（不传保持原值）")
        String status) {
}
