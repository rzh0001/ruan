package com.ruanzh.job.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 应用运行时日志文件查看结果。
 *
 * @author ruanzh
 * @since 1.0
 */
public record RuntimeLogVO(
        /* 本次返回内容，敏感信息已脱敏，过滤后按行拼接 */
        @Schema(description = "日志正文（已脱敏）") String content,
        /* 下次轮询使用的字节偏移；归档文件解压后按解压字节计算 */
        @Schema(description = "下次增量拉取的字节偏移") Long nextOffset,
        /* 当前读取的日志文件名 */
        @Schema(description = "日志文件名") String fileName,
        /* 本次读取的字节数 */
        @Schema(description = "本次读取字节数") Long bytesRead,
        /* 是否还有未读取内容 */
        @Schema(description = "是否还有未读取内容") Boolean hasMore
) {
}
