package com.ruanzh.job.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * JobLogQueryDto 定时任务调度日志查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record JobLogQueryDto(
        /* 任务名称 */
        @Size(max = 64)
        @Schema(description = "任务名称")
        String jobName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}