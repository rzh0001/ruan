package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysPositionQueryDto 职位查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysPositionQueryDto(
        /* 职位名称 */
        @Size(max = 50)
        @Schema(description = "职位名称")
        String positionName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}