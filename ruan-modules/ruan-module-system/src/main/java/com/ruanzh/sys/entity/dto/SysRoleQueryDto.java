package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysRoleQueryDto 角色查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRoleQueryDto(
        /* 角色名称 */
        @Size(max = 50)
        @Schema(description = "角色名称")
        String roleName,
        /* 角色编码 */
        @Size(max = 50)
        @Schema(description = "角色编码")
        String roleCode,
        /* 角色作用域：system=系统角色，project=项目角色；不传默认只查 system（项目角色不串入系统角色管理） */
        @Size(max = 16)
        @Schema(description = "角色作用域：system=系统角色，project=项目角色；不传默认 system")
        String scope,
        /* 角色描述 */
        @Size(max = 200)
        @Schema(description = "角色描述")
        String description,
        /* 数据权限范围：1全部，2本部门及下级，3本部门，4仅本人 */
        @Schema(description = "数据权限范围：1全部，2本部门及下级，3本部门，4仅本人")
        Integer dataScope,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
