package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * SysRoleMenuVO 角色菜单关联视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysRoleMenuVO 角色菜单关联视图对象")
public record SysRoleMenuVO(
    /* ID */
    @Schema(description = "ID")
    UUID id,
    /* 角色ID */
    @Schema(description = "角色ID")
    UUID roleId,
    /* 菜单ID */
    @Schema(description = "菜单ID")
    UUID menuId) {
}