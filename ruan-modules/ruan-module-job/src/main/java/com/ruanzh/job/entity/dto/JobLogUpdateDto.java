package com.ruanzh.job.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import com.ruanzh.job.entity.JobLog;

/**
 * JobLogUpdateDto 定时任务调度日志更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record JobLogUpdateDto(
        /* 任务日志ID */
        @NotNull
        @Schema(description = "任务日志ID")
        UUID id,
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
        /* 调用目标 */
        @NotBlank
        @Size(max = 256)
        @Schema(description = "调用目标")
        String invokeTarget,
        /* 任务参数 */
        @Size(max = 500)
        @Schema(description = "任务参数")
        String jobParams,
        /* 日志信息 */
        @Size(max = 500)
        @Schema(description = "日志信息")
        String jobMessage,
        /* 链路追踪编号 */
        @Size(max = 64)
        @Schema(description = "链路追踪编号")
        String traceId,
        /* 执行状态（0正常 1失败） */
        @Schema(description = "执行状态（0正常 1失败）")
        Integer status,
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

    public JobLog toEntity() {
        JobLog entity = new JobLog();
        entity.setId(id());
        entity.setJobName(jobName());
        entity.setJobGroup(jobGroup());
        entity.setInvokeTarget(invokeTarget());
        entity.setJobParams(jobParams());
        entity.setJobMessage(jobMessage());
        entity.setTraceId(traceId());
        entity.setStatus(status());
        entity.setExceptionInfo(exceptionInfo());
        entity.setStartTime(startTime());
        entity.setStopTime(stopTime());
        entity.setCostTime(costTime());
        return entity;
    }

    /**
     * 转换为实体对象（基于现有实体合并DTO字段）
     *
     * @param existing 现有实体（用于保留不更新的字段）
     * @return JobLog实体
     */
    public JobLog toEntity(JobLog existing) {
        existing.setId(this.id());
        existing.setJobName(this.jobName());
        existing.setJobGroup(this.jobGroup());
        existing.setInvokeTarget(this.invokeTarget());
        existing.setJobParams(this.jobParams());
        existing.setJobMessage(this.jobMessage());
        existing.setTraceId(this.traceId());
        existing.setStatus(this.status());
        existing.setExceptionInfo(this.exceptionInfo());
        existing.setStartTime(this.startTime());
        existing.setStopTime(this.stopTime());
        existing.setCostTime(this.costTime());
        return existing;
    }
}