package com.ruanzh.job.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.validation.ValidCron;


/**
 * JobInfoCreateDto 定时任务调度创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record JobInfoCreateDto(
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
        @ValidCron(message = "Cron 表达式格式非法，应为 Quartz 6/7 位：秒 分 时 日 月 周 [年]")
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
}