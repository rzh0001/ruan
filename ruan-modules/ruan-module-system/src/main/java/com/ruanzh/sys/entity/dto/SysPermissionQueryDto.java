package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysPermissionQueryDto 权限查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysPermissionQueryDto(
        /* 权限名称 */
        @Size(max = 50)
        @Schema(description = "权限名称")
        String permissionName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}