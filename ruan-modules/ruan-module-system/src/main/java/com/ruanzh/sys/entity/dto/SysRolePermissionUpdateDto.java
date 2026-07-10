package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysRolePermission;


/**
 * SysRolePermissionUpdateDto 角色权限关联更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRolePermissionUpdateDto(
        /* ID */
        @NotNull
        @Schema(description = "ID")
        Long id,
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        Long roleId,
        /* 权限ID */
        @NotNull
        @Schema(description = "权限ID")
        Long permissionId
) {
    public SysRolePermission toEntity() {
        SysRolePermission entity = new SysRolePermission();
        entity.setId(id());
        entity.setRoleId(roleId());
        entity.setPermissionId(permissionId());
        return entity;
    }
}