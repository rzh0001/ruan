package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 字典表查询DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "字典表查询DTO")
public record SysDictQueryDto(
    
    @Schema(description = "字典名称")
    String dictName,
    
    @Schema(description = "字典标识")
    String dictCode,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
