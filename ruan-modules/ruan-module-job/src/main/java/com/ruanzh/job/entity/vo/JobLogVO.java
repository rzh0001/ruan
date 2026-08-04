package com.ruanzh.job.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * JobLogVO 定时任务调度日志视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "JobLogVO 定时任务调度日志视图对象")
public record JobLogVO(
    /* 任务日志ID */
    @Schema(description = "任务日志ID")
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
    /* 日志信息 */
    @Schema(description = "日志信息")
    String jobMessage,
    /* 执行状态（0正常 1失败） */
    @Schema(description = "执行状态（0正常 1失败）")
    Integer status,
    /* 异常信息 */
    @Schema(description = "异常信息")
    String exceptionInfo,
    /* 开始时间 */
    @Schema(description = "开始时间")
    LocalDateTime startTime,
    /* 结束时间 */
    @Schema(description = "结束时间")
    LocalDateTime stopTime,
    /* 耗时(毫秒) */
    @Schema(description = "耗时(毫秒)")
    Long costTime
) {
}