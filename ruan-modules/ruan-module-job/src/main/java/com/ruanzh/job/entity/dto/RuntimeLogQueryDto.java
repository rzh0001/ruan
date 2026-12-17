package com.ruanzh.job.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 应用运行时日志查询参数。
 *
 * @author ruanzh
 * @since 1.0
 */
public record RuntimeLogQueryDto(
        /* 日志文件名，为空时默认读取活动文件；服务端按白名单校验，禁止路径穿越 */
        @Size(max = 200)
        @Pattern(regexp = "[^/\\\\]*", message = "日志文件名非法")
        @Schema(description = "日志文件名（留空读取活动文件）")
        String fileName,
        /* 关键字过滤：匹配整行日志，服务端在脱敏后匹配 */
        @Size(max = 100)
        @Schema(description = "关键字过滤（脱敏后按整行匹配）")
        String keyword,
        /* 任务名过滤：匹配日志中的任务名称或调用目标 */
        @Size(max = 100)
        @Schema(description = "任务名过滤（按整行匹配）")
        String jobName,
        /* traceId 过滤：按日志行中的 [%X{traceId}] 字段精确匹配 */
        @Size(max = 64)
        @Schema(description = "链路追踪编号过滤（精确匹配日志行中的 traceId）")
        String traceId,
        /* 最大返回行数 */
        @Min(1)
        @Max(500)
        @Schema(description = "最大返回行数（1~500）")
        Integer lineLimit,
        /* 起始字节偏移，用于实时模式拉取增量 */
        @Min(0)
        @Schema(description = "起始字节偏移")
        Long offset
) {
}
