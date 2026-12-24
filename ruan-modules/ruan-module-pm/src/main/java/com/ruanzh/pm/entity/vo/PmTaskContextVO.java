package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Agent 一次性上下文包（{@code GET /api/pm/task/{id}/context}，PM 技术设计 §4.5 / PRD §8.1）。
 *
 * <p>= 任务本体视图（{@code task/standards/project/plan}，与详情同一装配器）+ {@code activities}（最近 50 条，
 * 含 sessionId/model）+ {@code attachments}（含 attachmentId/fileId/downloadUrl）+ {@code badCases}
 * （本任务的 bad case）+ {@code checklistBadCases}（同项目已沉淀检查项 status=checklist）。</p>
 *
 * @param task              任务本体
 * @param standards         验收标准（含测试案例）
 * @param project           项目基础信息
 * @param plan              所属计划（可为空）
 * @param activities        最近 50 条活动（按 created 倒序，含 sessionId/model）
 * @param attachments       任务相关附件（含受控 downloadUrl）
 * @param badCases          本任务的 Bad Case
 * @param checklistBadCases 同项目已沉淀检查项（status=checklist）
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "Agent 任务上下文包")
public record PmTaskContextVO(
        @Schema(description = "任务本体") PmTaskVO task,
        @Schema(description = "验收标准（含测试案例）") List<PmTaskStandardVO> standards,
        @Schema(description = "项目基础信息") PmProjectBriefVO project,
        @Schema(description = "所属计划（可为空）") PmPlanVO plan,
        @Schema(description = "最近50条活动（含sessionId/model）") List<PmTaskActivityVO> activities,
        @Schema(description = "任务相关附件（含受控downloadUrl）") List<PmTaskAttachmentVO> attachments,
        @Schema(description = "本任务的Bad Case") List<PmBadCaseVO> badCases,
        @Schema(description = "同项目已沉淀检查项（status=checklist）") List<PmBadCaseVO> checklistBadCases) {
}
