package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 职位表查询DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "职位表查询DTO")
public record SysPositionQueryDto(
    
    @Schema(description = "职位名称")
    String positionName,
    
    @Schema(description = "职位编码")
    String positionCode,
    
    @Schema(description = "状态")
    Integer status,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
