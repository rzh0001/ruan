package com.ruanzh.sys.com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * SysRolePermissionVO 角色权限关联视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysRolePermissionVO 角色权限关联视图对象")
public record SysRolePermissionVO(
    /* ID */
    @Schema(description = "ID")
    Long id,
    /* 角色ID */
    @Schema(description = "角色ID")
    Long roleId,
    /* 权限ID */
    @Schema(description = "权限ID")
    Long permissionId
) {
}