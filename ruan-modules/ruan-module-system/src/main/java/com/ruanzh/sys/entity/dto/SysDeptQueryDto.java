package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 部门表查询DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "部门表查询DTO")
public record SysDeptQueryDto(
    
    @Schema(description = "部门名称")
    String deptName,
    
    @Schema(description = "部门编码")
    String deptCode,
    
    @Schema(description = "状态")
    Integer status,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
