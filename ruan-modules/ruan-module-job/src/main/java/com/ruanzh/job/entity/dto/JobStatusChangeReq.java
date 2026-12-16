package com.ruanzh.job.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 定时任务状态变更请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record JobStatusChangeReq(
        /* 目标状态：0正常、1暂停 */
        @NotNull(message = "任务状态不能为空")
        @Schema(description = "目标状态：0正常、1暂停", example = "1")
        Integer status
) {
}
