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
        /* 模块 */
        @Size(max = 50)
        @Schema(description = "模块")
        String module,
        /* 配置组 */
        @Size(max = 30)
        @Schema(description = "配置组")
        String group,
        /* 键 */
        @Size(max = 50)
        @Schema(description = "键")
        String code,
        /* 值 */
        @Size(max = 100)
        @Schema(description = "值")
        String value,
        /* 描述 */
        @Size(max = 200)
        @Schema(description = "描述")
        String remark,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}