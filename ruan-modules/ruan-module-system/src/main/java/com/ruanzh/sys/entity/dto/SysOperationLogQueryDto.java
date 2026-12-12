package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 操作审计日志分页查询条件。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "操作审计日志查询条件")
public record SysOperationLogQueryDto(

        @Schema(description = "业务模块（精确匹配）")
        @Size(max = 64, message = "模块长度不能超过 64")
        String module,

        @Schema(description = "操作人名称（模糊匹配）")
        @Size(max = 64, message = "操作人名称长度不能超过 64")
        String operatorName,

        @Schema(description = "执行状态：1 成功 0 失败")
        Integer status,

        @Schema(description = "操作时间起始（含）")
        LocalDateTime startTime,

        @Schema(description = "操作时间截止（含）")
        LocalDateTime endTime,

        @Schema(description = "页码，从 1 开始")
        @Min(value = 1, message = "页码必须从 1 开始")
        Integer pageNum,

        @Schema(description = "每页条数，最大 200")
        @Min(value = 1, message = "每页条数最小为 1")
        @Max(value = 200, message = "每页条数最大为 200")
        Integer pageSize
) {
}
