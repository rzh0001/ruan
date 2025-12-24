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

        /* 菜单编码 */
        @Size(max = 50)
        @Schema(description = "菜单编码")
        String menuCode,

        /* 菜单标题 */
        @Size(max = 50)
        @Schema(description = "菜单标题")
        String title,

        /* 权限标识 */
        @Size(max = 100)
        @Schema(description = "权限标识")
        String permissionCode,

        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status,

        /* 父菜单ID，用于过滤子菜单 */
        @Schema(description = "父菜单ID，用于过滤子菜单")
        Long parentId,

        /* 菜单类型：1目录，2菜单，3按钮 */
        @Schema(description = "菜单类型：1目录，2菜单，3按钮")
        Integer menuType,
    
        /* 分页参数 */
        @Schema(description = "页码")
        Integer pageNum,
    
        @Schema(description = "每页大小")
        Integer pageSize
) {
}