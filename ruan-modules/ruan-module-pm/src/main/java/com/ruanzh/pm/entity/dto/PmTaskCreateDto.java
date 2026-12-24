package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * 创建任务请求体（{@code POST /api/pm/task}，项目域 {@code pm:task:create}，PM 技术设计 §4.2 / §6.6）。
 *
 * <p>必填 {@code projectId/type/title}；可选 {@code status}（须属于该项目生效状态集合，默认 {@code backlog}）、
 * {@code description/priority}（默认 3）、{@code assigneeId/parentId/planId/estimate}，以及初始验收标准/案例
 * {@code standards:[{content, cases?:[{content}]}]}（同事务写入）。服务端生成 {@code id}（UUID v7）、
 * {@code num}（{@code pm_project.num_seq} 事务计数器，{@code PmTaskNoAllocator}）、{@code reporterId}（当前账户），
 * 并把 {@code projectId} 冗余到子表；同时写一条 {@code operation=system} 活动。</p>
 *
 * @param projectId   所属项目 ID（必填）
 * @param type        类型：epic|story|task|bug|subtask（必填）
 * @param title       任务标题（必填）
 * @param status      状态 code（可空，默认 backlog，须属于该项目生效状态集合）
 * @param description 描述（可空）
 * @param priority    优先级 1-5（可空，默认 3）
 * @param assigneeId  执行人账户 ID（可空，须为项目成员）
 * @param parentId    父任务 ID（可空，须同项目且满足层级/类型规则）
 * @param planId      所属计划 ID（可空，须同项目）
 * @param estimate    估点/工时（可空）
 * @param standards   初始验收标准（可空；每条可带 cases）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskCreateDto(
        @NotNull(message = "项目ID不能为空")
        @Schema(description = "所属项目ID")
        UUID projectId,
        @NotBlank(message = "任务类型不能为空")
        @Pattern(regexp = PmStatus.TASK_TYPE_REGEX, message = "任务类型只能是 epic、story、task、bug 或 subtask")
        @Schema(description = "类型：epic|story|task|bug|subtask")
        String type,
        @NotBlank(message = "任务标题不能为空")
        @Size(max = 500, message = "任务标题长度不能超过 500")
        @Schema(description = "任务标题")
        String title,
        @Size(max = 64, message = "状态code长度不能超过 64")
        @Schema(description = "状态code（可空，默认 backlog）")
        String status,
        @Size(max = 50000, message = "任务描述长度不能超过 50000")
        @Schema(description = "任务描述（JSON/Markdown）")
        String description,
        @Min(value = 1, message = "优先级最小为 1")
        @Max(value = 5, message = "优先级最大为 5")
        @Schema(description = "优先级 1-5（默认 3）")
        Integer priority,
        @Schema(description = "执行人账户ID")
        UUID assigneeId,
        @Schema(description = "父任务ID")
        UUID parentId,
        @Schema(description = "所属计划ID")
        UUID planId,
        @Min(value = 0, message = "估点不能为负数")
        @Schema(description = "估点/工时")
        Integer estimate,
        @Valid
        @Schema(description = "初始验收标准（含可选测试案例）")
        List<PmTaskStandardItemDto> standards) {
}
