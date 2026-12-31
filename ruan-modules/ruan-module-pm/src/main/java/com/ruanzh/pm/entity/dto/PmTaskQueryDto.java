package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * 任务列表查询参数（{@code GET /api/pm/task}，PM 技术设计 §4.4）。
 *
 * <p>筛选项全部可空：{@code projectId} 不传时按项目维度数据权限自动过滤到「我参与的所有项目」；
 * 分页默认 1/10、上限 100；排序默认 {@code updated desc}。</p>
 *
 * @param projectId  项目 ID（可空；传入时须为可见项目）
 * @param status     状态 code
 * @param type       类型：epic|story|task|bug|subtask
 * @param assigneeId 执行人账户 ID
 * @param reporterId 报告人账户 ID
 * @param parentId   父任务 ID
 * @param planId     所属计划 ID
 * @param keyword    关键字（模糊匹配 title/description）
 * @param titleKeyword 标题关键字（仅模糊匹配 title，不匹配 description）
 * @param pageNum    页码（从 1 开始，可空默认 1）
 * @param pageSize   每页大小（默认 10，上限 100）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskQueryDto(
        @Schema(description = "所属项目ID（可空）")
        UUID projectId,
        @Size(max = 64, message = "状态code长度不能超过 64")
        @Schema(description = "状态code")
        String status,
        @Size(max = 32, message = "类型长度不能超过 32")
        @Schema(description = "类型：epic|story|task|bug|subtask")
        String type,
        @Schema(description = "执行人账户ID")
        UUID assigneeId,
        @Schema(description = "报告人账户ID")
        UUID reporterId,
        @Schema(description = "父任务ID")
        UUID parentId,
        @Schema(description = "所属计划ID")
        UUID planId,
        @Size(max = 100, message = "关键字长度不能超过 100")
        @Schema(description = "关键字（模糊匹配标题/描述）")
        String keyword,
        @Size(max = 100, message = "标题关键字长度不能超过 100")
        @Schema(description = "标题关键字（仅模糊匹配标题）")
        String titleKeyword,
        @Min(value = 1, message = "页码必须从 1 开始")
        @Schema(description = "页码（从 1 开始）")
        Integer pageNum,
        @Min(value = 1, message = "每页条数最小为 1")
        @Max(value = 100, message = "每页条数最大为 100")
        @Schema(description = "每页条数（默认 10，最大 100）")
        Integer pageSize) {
}
