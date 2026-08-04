package com.ruanzh.job.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.job.entity.JobInfo;


/**
 * JobInfoUpdateDto 定时任务调度更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record JobInfoUpdateDto(
        /* 任务ID */
        @NotNull
        @Schema(description = "任务ID")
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
        /* cron执行表达式 */
        @Size(max = 255)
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
        @Size(max = 500)
        @Schema(description = "备注信息")
        String remark
) {

    public JobInfo toEntity() {
        JobInfo entity = new JobInfo();
        entity.setId(id());
        entity.setJobName(jobName());
        entity.setJobGroup(jobGroup());
        entity.setInvokeTarget(invokeTarget());
        entity.setJobParams(jobParams());
        entity.setCronExpression(cronExpression());
        entity.setMisfirePolicy(misfirePolicy());
        entity.setConcurrent(concurrent());
        entity.setStatus(status());
        entity.setRemark(remark());
        return entity;
    }

    /**
     * 转换为实体对象（基于现有实体合并DTO字段）
     *
     * @param existing 现有实体（用于保留不更新的字段）
     * @return JobInfo实体
     */
    public JobInfo toEntity(JobInfo existing) {
        existing.setId(this.id());
        existing.setJobName(this.jobName());
        existing.setJobGroup(this.jobGroup());
        existing.setInvokeTarget(this.invokeTarget());
        existing.setJobParams(this.jobParams());
        existing.setCronExpression(this.cronExpression());
        existing.setMisfirePolicy(this.misfirePolicy());
        existing.setConcurrent(this.concurrent());
        existing.setStatus(this.status());
        existing.setRemark(this.remark());
        return existing;
    }
}