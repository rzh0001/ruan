package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysDeptQueryDto 部门查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDeptQueryDto(
        /* 部门名称 */
        @Size(max = 50)
        @Schema(description = "部门名称")
        String deptName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}