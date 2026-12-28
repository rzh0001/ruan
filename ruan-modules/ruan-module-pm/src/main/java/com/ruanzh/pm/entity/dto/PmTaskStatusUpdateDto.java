package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 改状态请求体（{@code PUT /api/pm/task/{id}/status}，项目域 {@code pm:task:edit} 或任务执行人 +
 * {@code pm:task:verify}，PM 技术设计 §4.6）。
 *
 * <p>状态自由编辑、无流程控制/无 DoD 门禁；{@code status} 须属于该项目生效状态集合
 * （全局模板 + 项目覆盖，数据推导）；带 {@code version} 乐观锁（命中 0 行 → 409）。</p>
 *
 * @param status    目标状态 code（必填，须属于该项目生效状态集合）
 * @param version   乐观锁版本（必填）
 * @param note      备注（可空，写入 edit 活动 body）
 * @param sessionId AI 会话 ID（可空）
 * @param model     执行模型（可空）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskStatusUpdateDto(
        @NotBlank(message = "状态code不能为空")
        @Size(max = 64, message = "状态code长度不能超过 64")
        @Schema(description = "目标状态code")
        String status,
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
        @Size(max = 10000, message = "备注长度不能超过 10000")
        @Schema(description = "备注")
        String note,
        @Size(max = 128, message = "会话ID长度不能超过 128")
        @Schema(description = "AI会话ID")
        String sessionId,
        @Size(max = 64, message = "模型名长度不能超过 64")
        @Schema(description = "执行所用模型")
        String model) {
}
