package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * 评论+状态/标准 请求体（{@code POST /api/pm/task/{id}/comments-with-status}，PM 技术设计 §4.6）。
 *
 * <p>一步完成：评论（{@code note}/{@code attachmentIds}）+ 可选改状态（{@code status}）+ 可选勾选验收标准
 * （{@code standards}）+ 可选验收证据（{@code evidence}）。顶层 {@code version} 为 {@code pm_task.version}
 * （改 {@code status} 时必填）；{@code standards[].version} 为 {@code pm_task_standard.version}
 * （必填）；同一事务校验/递增，任一命中 0 行 → 409。无 DoD 门禁；纯追加评论/附件不填 {@code version}。</p>
 *
 * <p>按请求实际包含的动作判项目域权限：带评论 → {@code pm:task:comment}；改 {@code status} →
 * {@code pm:task:edit} 或任务执行人 + {@code pm:task:verify}；带 {@code standards} 或 {@code evidence} →
 * {@code pm:task:verify}。</p>
 *
 * @param note          评论正文（可空）
 * @param attachmentIds 评论附件文件 ID 列表（{@code sys_file.id}；可空，挂 owner_type=activity）
 * @param evidence      验收证据（标准 + 文件；可空，挂 owner_type=standard）
 * @param status        目标状态 code（可空；改时 version 必填）
 * @param standards     验收标准状态更新项（可空；每项带 id/status/version）
 * @param version       {@code pm_task.version}（改 status 时必填；未改 status 可空）
 * @param sessionId     AI 会话 ID（可空）
 * @param model         执行模型（可空）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskCommentWithStatusDto(
        @Size(max = 10000, message = "评论内容长度不能超过 10000")
        @Schema(description = "评论正文")
        String note,
        @Size(max = 50, message = "附件数量不能超过 50")
        @Schema(description = "评论附件文件ID列表（sys_file.id）")
        List<UUID> attachmentIds,
        @Valid
        @Size(max = 50, message = "证据数量不能超过 50")
        @Schema(description = "验收证据（挂验收标准）")
        List<PmStandardEvidenceDto> evidence,
        @Size(max = 64, message = "状态code长度不能超过 64")
        @Schema(description = "目标状态code（可空；改时 version 必填）")
        String status,
        @Valid
        @Size(max = 50, message = "验收标准数量不能超过 50")
        @Schema(description = "验收标准状态更新项")
        List<PmStandardStatusUpdateDto> standards,
        @Schema(description = "pm_task.version（改 status 时必填）")
        Long version,
        @Size(max = 128, message = "会话ID长度不能超过 128")
        @Schema(description = "AI会话ID")
        String sessionId,
        @Size(max = 64, message = "模型名长度不能超过 64")
        @Schema(description = "执行所用模型")
        String model) {
}
