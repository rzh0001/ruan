package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysRolePermission;


/**
 * SysRolePermissionCreateDto 角色权限关联创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRolePermissionCreateDto(
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        UUID roleId,
        /* 权限ID */
        @NotNull
        @Schema(description = "权限ID")
        UUID permissionId) {
    public SysRolePermission toEntity() {
        SysRolePermission entity = new SysRolePermission();
        entity.setRoleId(roleId());
        entity.setPermissionId(permissionId());
        return entity;
    }
}