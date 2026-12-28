package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 应用查询参数。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "应用查询DTO")
public record SysAppQueryDto(
        @Schema(description = "应用编码")
        String appCode,

        @Schema(description = "应用名称")
        String appName,

        @Schema(description = "状态：1启用，0停用")
        Integer status,

        @Schema(description = "页码")
        Integer pageNum,

        @Schema(description = "每页大小")
        Integer pageSize
) {
}
