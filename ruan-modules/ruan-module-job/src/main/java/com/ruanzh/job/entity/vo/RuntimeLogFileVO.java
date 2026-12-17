package com.ruanzh.job.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 可读日志文件摘要。
 *
 * @author ruanzh
 * @since 1.0
 */
public record RuntimeLogFileVO(
        /* 文件名，作为读取接口 fileName 参数 */
        @Schema(description = "日志文件名") String fileName,
        /* 文件大小（字节） */
        @Schema(description = "文件大小（字节）") Long size,
        /* 最后修改时间（毫秒时间戳） */
        @Schema(description = "最后修改时间（毫秒时间戳）") Long lastModified,
        /* 是否为当前活动文件 */
        @Schema(description = "是否为活动文件") Boolean active
) {
}
