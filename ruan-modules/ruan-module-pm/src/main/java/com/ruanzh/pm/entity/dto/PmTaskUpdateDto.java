package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * 普通更新任务请求体（{@code PUT /api/pm/task/{id}}，项目域 {@code pm:task:edit}，PM 技术设计 §4.3）。
 *
 * <p>可改 {@code title/description/type/priority/status/assigneeId/parentId/planId/estimate}；
 * 禁止改 {@code projectId/num/id/reporterId/created/deleted/version（仅作条件）/ createdBy}。
 * 整体更新语义：可空字段（{@code description/assigneeId/parentId/planId/estimate}）未传即置空，
 * {@code status}/{@code priority} 未传保持原值；{@code status} 须属于该项目生效状态集合。
 * 必带 {@code version}（命中 0 行 → 409「数据已被其他用户修改，请刷新后重试」）。</p>
 *
 * @param version     乐观锁版本（必填）
 * @param title       标题（必填）
 * @param description 描述（可空，未传即置空）
 * @param type        类型：epic|story|task|bug|subtask（必填）
 * @param priority    优先级 1-5（可空，不传保持原值）
 * @param status      状态 code（可空，不传保持原值；须属于该项目生效状态集合）
 * @param assigneeId  执行人账户 ID（可空，未传即置空；须为项目成员）
 * @param parentId    父任务 ID（可空，未传即置空；须同项目且满足层级/类型规则）
 * @param planId      所属计划 ID（可空，未传即置空；须同项目）
 * @param estimate    估点/工时（可空，未传即置空）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskUpdateDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
        @NotBlank(message = "任务标题不能为空")
        @Size(max = 500, message = "任务标题长度不能超过 500")
        @Schema(description = "任务标题")
        String title,
        @Size(max = 50000, message = "任务描述长度不能超过 50000")
        @Schema(description = "任务描述（未传即置空）")
        String description,
        @NotBlank(message = "任务类型不能为空")
        @Pattern(regexp = PmStatus.TASK_TYPE_REGEX, message = "任务类型只能是 epic、story、task、bug 或 subtask")
        @Schema(description = "类型：epic|story|task|bug|subtask")
        String type,
        @Min(value = 1, message = "优先级最小为 1")
        @Max(value = 5, message = "优先级最大为 5")
        @Schema(description = "优先级 1-5（不传保持原值）")
        Integer priority,
        @Size(max = 64, message = "状态code长度不能超过 64")
        @Schema(description = "状态code（不传保持原值）")
        String status,
        @Schema(description = "执行人账户ID（未传即置空）")
        UUID assigneeId,
        @Schema(description = "父任务ID（未传即置空）")
        UUID parentId,
        @Schema(description = "所属计划ID（未传即置空）")
        UUID planId,
        @Min(value = 0, message = "估点不能为负数")
        @Schema(description = "估点/工时（未传即置空）")
        Integer estimate) {
}
