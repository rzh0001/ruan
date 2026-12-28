package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 菜单表查询DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "菜单表查询DTO")
public record SysMenuQueryDto(

    @Schema(description = "归属应用ID")
    UUID appId,

    @Schema(description = "菜单名称")
    String menuName,
    
    @Schema(description = "菜单编码")
    String menuCode,
    
    @Schema(description = "上级菜单")
    UUID parentId,
    
    @Schema(description = "菜单类型")
    Integer menuType,
    
    @Schema(description = "菜单标题")
    String title,
    
    @Schema(description = "权限标识")
    String permissionCode,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
