package com.ruanzh.job.entity.dto;

import com.ruanzh.job.entity.JobLog;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.lang.Boolean;

/**
 * JobLogUR 定时任务调度日志更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = JobLog.class, reverseConvertGenerate = false)
public record JobLogUR(
        /* 任务日志ID */
        @NotNull
        @Schema(description = "任务日志ID")
        Long id,
        /* 任务名称 */
        @NotBlank
        @Size(max = 64)
        @Schema(description = "任务名称")
        String jobName,
        /* 任务组名 */
        @NotBlank
        @Size(max = 64)
        @Schema(description = "任务组名")
        String jobGroup,
        /* 调用目标字符串 */
        @NotBlank
        @Size(max = 500)
        @Schema(description = "调用目标字符串")
        String invokeTarget,
        /* 任务参数 */
        @Size(max = 500)
        @Schema(description = "任务参数")
        String jobParams,
        /* 日志信息 */
        @Size(max = 500)
        @Schema(description = "日志信息")
        String jobMessage,
        /* 执行状态（0正常 1失败） */
        @Schema(description = "执行状态（0正常 1失败）")
        Boolean status,
        /* 异常信息 */
        @Size(max = 2000)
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