package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * 新建计划请求体（{@code POST /api/pm/project/{projectId}/plans}，项目域 {@code pm:plan:create}）。
 *
 * @param name      计划名称
 * @param goal      计划目标（可空）
 * @param startDate 计划开始日期（可空）
 * @param endDate   计划结束日期（可空；与 startDate 同时提供时不得早于 startDate）
 * @param status    状态 {@code planned|active|closed}（可空，默认 {@code planned}）
 * @author ruanzh
 * @since 1.0
 */
public record PmPlanCreateDto(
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
        @Schema(description = "状态：planned|active|closed（默认 planned）")
        String status) {
}
