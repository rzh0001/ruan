package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysPermission;


/**
 * SysPermissionUpdateDto 权限更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysPermissionUpdateDto(
        /* 权限ID */
        @NotNull
        @Schema(description = "权限ID")
        Long id,
        /* 权限名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "权限名称")
        String permissionName,
        /* 权限编码 */
        @Size(max = 100)
        @Schema(description = "权限编码")
        String permissionCode,
        /* 权限类型：3接口权限 */
        @Schema(description = "权限类型：3接口权限")
        Integer permissionType,
        /* 资源URL */
        @Size(max = 200)
        @Schema(description = "资源URL")
        String resourceUrl,
        /* 请求方法：GET,POST,PUT,DELETE等 */
        @Size(max = 10)
        @Schema(description = "请求方法：GET,POST,PUT,DELETE等")
        String requestMethod,
        /* 权限描述 */
        @Size(max = 200)
        @Schema(description = "权限描述")
        String description,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status
) {
    public SysPermission toEntity() {
        SysPermission entity = new SysPermission();
        entity.setId(id());
        entity.setPermissionName(permissionName());
        entity.setPermissionCode(permissionCode());
        entity.setPermissionType(permissionType());
        entity.setResourceUrl(resourceUrl());
        entity.setRequestMethod(requestMethod());
        entity.setDescription(description());
        entity.setSortOrder(sortOrder());
        entity.setStatus(status());
        return entity;
    }
}