package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * 项目列表查询参数（{@code GET /api/pm/project}）：按项目维度数据权限自动过滤（只返回我参与的项目）。
 *
 * @param keyword  关键字（模糊匹配项目 name / key，可空）
 * @param pageNum  页码（从 1 开始，可空默认 1）
 * @param pageSize 每页大小（默认 10，上限 100）
 * @param projectId 项目 ID（可空；API Key 请求必填且须持有 {@code pm:project:read}，web 可空、行为不变）
 * @author ruanzh
 * @since 1.0
 */
public record PmProjectQueryDto(
        @Size(max = 100, message = "关键字长度不能超过 100")
        @Schema(description = "关键字（模糊匹配项目名称/KEY）")
        String keyword,
        @Min(value = 1, message = "页码必须从 1 开始")
        @Schema(description = "页码（从 1 开始）")
        Integer pageNum,
        @Min(value = 1, message = "每页条数最小为 1")
        @Max(value = 100, message = "每页条数最大为 100")
        @Schema(description = "每页条数（默认 10，最大 100）")
        Integer pageSize,
        @Schema(description = "项目 ID（可选筛选；API Key 请求必填）")
        UUID projectId) {
}
