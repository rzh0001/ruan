package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysConfigQueryDto 系统配置查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysConfigQueryDto(
        /* 参数名称 */
        @Size(max = 50)
        @Schema(description = "参数名称")
        String configName,
        /* 参数键名 */
        @Size(max = 50)
        @Schema(description = "参数键名")
        String configKey,
        /* 参数键值 */
        @Size(max = 500)
        @Schema(description = "参数键值")
        String configValue,
        /* 备注 */
        @Size(max = 200)
        @Schema(description = "备注")
        String remark,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
