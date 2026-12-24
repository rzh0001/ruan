package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 计划/排期视图对象（{@code pm_plan}，响应不暴露 deleted/delete_time）。
 *
 * @param id        计划 ID（UUID v7）
 * @param projectId 所属项目
 * @param name      计划名称
 * @param goal      计划目标
 * @param startDate 计划开始（yyyy-MM-dd）
 * @param endDate   计划结束（yyyy-MM-dd）
 * @param status    状态：planned|active|closed
 * @param created   创建时间
 * @param createdBy 创建人
 * @param updated   更新时间
 * @param updatedBy 更新人
 * @param version   乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "计划/排期视图对象")
public record PmPlanVO(
        @Schema(description = "计划ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "计划名称") String name,
        @Schema(description = "计划目标") String goal,
        @Schema(description = "计划开始") LocalDate startDate,
        @Schema(description = "计划结束") LocalDate endDate,
        @Schema(description = "状态：planned|active|closed") String status,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version) {
}
