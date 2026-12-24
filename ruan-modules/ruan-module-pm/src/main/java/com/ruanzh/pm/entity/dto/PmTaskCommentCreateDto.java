package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * 评论请求体（{@code POST /api/pm/task/{id}/comments}，项目域 {@code pm:task:comment}，PM 技术设计 §4.6）。
 *
 * <p>{@code note} 或 {@code attachmentIds} 至少一项非空（取消 {@code extra}）；生成一条
 * {@code operation=comment} 活动；每个 fileId 写一条 {@code pm_task_attachment}
 * （{@code owner_type=activity, owner_id=该活动 id}）。{@code sessionId/model} 记到该活动上
 * （回溯 AI 会话与模型）。</p>
 *
 * @param note          评论正文（可空，与 attachmentIds 至少一项非空）
 * @param attachmentIds 附件文件 ID 列表（{@code sys_file.id}；可空）
 * @param sessionId     AI 会话 ID（可空）
 * @param model         执行模型（可空）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskCommentCreateDto(
        @Size(max = 10000, message = "评论内容长度不能超过 10000")
        @Schema(description = "评论正文")
        String note,
        @Size(max = 50, message = "附件数量不能超过 50")
        @Schema(description = "附件文件ID列表（sys_file.id）")
        List<UUID> attachmentIds,
        @Size(max = 128, message = "会话ID长度不能超过 128")
        @Schema(description = "AI会话ID")
        String sessionId,
        @Size(max = 64, message = "模型名长度不能超过 64")
        @Schema(description = "执行所用模型")
        String model) {
}
