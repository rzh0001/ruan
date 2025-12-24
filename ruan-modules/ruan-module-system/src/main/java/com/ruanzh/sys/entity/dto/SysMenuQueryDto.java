package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysMenuQueryDto 菜单查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysMenuQueryDto(
        /* 菜单名称 */
        @Size(max = 50)
        @Schema(description = "菜单名称")
        String menuName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}