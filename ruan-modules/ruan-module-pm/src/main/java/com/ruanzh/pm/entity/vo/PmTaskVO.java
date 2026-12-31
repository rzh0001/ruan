package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 任务视图对象（{@code pm_task}，响应不暴露 deleted/delete_time）。
 *
 * <p>任务 VO 额外带 {@code key}（{@code project.key + "-" + num}，如 {@code PROJ-123}）。</p>
 *
 * @param id          任务 ID（UUID v7）
 * @param projectId   所属项目
 * @param num         项目内序号
 * @param key         任务 key（{@code project.key + "-" + num}）
 * @param type        类型：epic|story|task|bug|subtask
 * @param title       标题
 * @param description 描述
 * @param status      状态 code（指向 pm_task_state.code）
 * @param priority    优先级 1-5
 * @param assigneeId  当前执行人账户 ID
 * @param reporterId  创建人/报告人账户 ID
 * @param parentId    父任务 ID
 * @param planId      所属计划 ID
 * @param estimate    估点/工时
 * @param created     创建时间
 * @param createdBy   创建人
 * @param updated         更新时间
 * @param updatedBy       更新人
 * @param version         乐观锁版本
 * @param standardsTotal  验收标准总数（列表与写接口聚合填充；无验收标准时为 0）
 * @param standardsPassed 验收标准已通过数（status=passed）
 * @param assigneeName    执行人显示名（昵称优先，空则真实姓名、登录名）
 * @param reporterName    报告人显示名（昵称优先，空则真实姓名、登录名）
 * @param statusName      状态显示名（来自项目生效状态字典，不硬编码）
 * @param statusColor     状态显示色（来自项目生效状态字典）
 * @param statusCategory  状态语义分类：todo|active|done（来自项目生效状态字典）
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "任务视图对象")
public record PmTaskVO(
        @Schema(description = "任务ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "项目内序号") Integer num,
        @Schema(description = "任务key（project.key + '-' + num）") String key,
        @Schema(description = "类型：epic|story|task|bug|subtask") String type,
        @Schema(description = "任务标题") String title,
        @Schema(description = "任务描述") String description,
        @Schema(description = "状态code") String status,
        @Schema(description = "优先级 1-5") Integer priority,
        @Schema(description = "当前执行人") UUID assigneeId,
        @Schema(description = "报告人/创建人") UUID reporterId,
        @Schema(description = "父任务ID") UUID parentId,
        @Schema(description = "所属计划ID") UUID planId,
        @Schema(description = "估点/工时") Integer estimate,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version,
        @Schema(description = "验收标准总数（列表/写接口聚合）") Integer standardsTotal,
        @Schema(description = "验收标准已通过数") Integer standardsPassed,
        @Schema(description = "执行人显示名（昵称优先）") String assigneeName,
        @Schema(description = "报告人显示名（昵称优先）") String reporterName,
        @Schema(description = "状态显示名（项目生效状态字典）") String statusName,
        @Schema(description = "状态显示色（项目生效状态字典）") String statusColor,
        @Schema(description = "状态语义分类：todo|active|done") String statusCategory) {
}
