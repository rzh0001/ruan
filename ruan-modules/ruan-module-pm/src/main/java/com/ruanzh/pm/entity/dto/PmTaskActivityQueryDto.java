package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 任务活动历史分页参数（{@code GET /api/pm/task/{id}/activities}，PM 技术设计 §4.5）。
 *
 * @param pageNum  页码（从 1 开始，可空默认 1）
 * @param pageSize 每页大小（默认 10，上限 100）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskActivityQueryDto(
        @Min(value = 1, message = "页码必须从 1 开始")
        @Schema(description = "页码（从 1 开始）")
        Integer pageNum,
        @Min(value = 1, message = "每页条数最小为 1")
        @Max(value = 100, message = "每页条数最大为 100")
        @Schema(description = "每页条数（默认 10，最大 100）")
        Integer pageSize) {
}
