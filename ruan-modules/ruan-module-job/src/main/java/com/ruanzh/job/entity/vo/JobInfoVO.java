package com.ruanzh.job.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * JobInfoVO 定时任务调度视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "JobInfoVO 定时任务调度视图对象")
public record JobInfoVO(
    /* 任务ID */
    @Schema(description = "任务ID")
    UUID id,
    /* 任务名称 */
    @Schema(description = "任务名称")
    String jobName,
    /* 任务组名 */
    @Schema(description = "任务组名")
    String jobGroup,
    /* 调用目标 */
    @Schema(description = "调用目标")
    String invokeTarget,
    /* 任务参数 */
    @Schema(description = "任务参数")
    String jobParams,
    /* cron执行表达式 */
    @Schema(description = "cron执行表达式")
    String cronExpression,
    /* 计划执行错误策略（1立即执行 2执行一次 3放弃执行） */
    @Schema(description = "计划执行错误策略（1立即执行 2执行一次 3放弃执行）")
    Integer misfirePolicy,
    /* 是否并发执行（0允许 1禁止） */
    @Schema(description = "是否并发执行（0允许 1禁止）")
    Integer concurrent,
    /* 状态（0正常 1暂停） */
    @Schema(description = "状态（0正常 1暂停）")
    Integer status,
    /* 备注信息 */
    @Schema(description = "备注信息")
    String remark
) {
}