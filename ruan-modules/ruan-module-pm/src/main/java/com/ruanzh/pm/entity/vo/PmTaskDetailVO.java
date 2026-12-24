package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 任务本体视图（{@code GET /api/pm/task/{id}}，前端详情/编辑页，轻量；PM 技术设计 §4.5）。
 *
 * <p>由 {@code task} VO + {@code standards}（含 {@code cases}）+ 项目/计划基础信息组成；完整 Agent 上下文走
 * {@code GET /api/pm/task/{id}/context}。两者底层复用同一装配器（{@code PmTaskViewAssembler}），避免字段漂移。</p>
 *
 * @param task      任务本体
 * @param standards 验收标准（含测试案例）
 * @param project   项目基础信息（名称、key、repoUrl/baseBranch）
 * @param plan      所属计划（可为空）
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "任务本体视图")
public record PmTaskDetailVO(
        @Schema(description = "任务本体") PmTaskVO task,
        @Schema(description = "验收标准（含测试案例）") List<PmTaskStandardVO> standards,
        @Schema(description = "项目基础信息") PmProjectBriefVO project,
        @Schema(description = "所属计划（可为空）") PmPlanVO plan) {
}
