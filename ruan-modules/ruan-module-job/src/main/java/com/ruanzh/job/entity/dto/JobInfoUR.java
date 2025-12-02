package com.ruanzh.job.entity.dto;

import com.ruanzh.job.entity.JobInfo;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.lang.Boolean;

/**
 * JobInfoUR 定时任务调度更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = JobInfo.class, reverseConvertGenerate = false)
public record JobInfoUR(
        /* 任务ID */
        @NotNull
        @Schema(description = "任务ID")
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
        /* cron执行表达式 */
        @Size(max = 255)
        @Schema(description = "cron执行表达式")
        String cronExpression,
        /* 计划执行错误策略（1立即执行 2执行一次 3放弃执行） */
        @Schema(description = "计划执行错误策略（1立即执行 2执行一次 3放弃执行）")
        Boolean misfirePolicy,
        /* 是否并发执行（0允许 1禁止） */
        @Schema(description = "是否并发执行（0允许 1禁止）")
        Boolean concurrent,
        /* 状态（0正常 1暂停） */
        @Schema(description = "状态（0正常 1暂停）")
        Boolean status,
        /* 备注信息 */
        @Size(max = 500)
        @Schema(description = "备注信息")
        String remark
) {
}