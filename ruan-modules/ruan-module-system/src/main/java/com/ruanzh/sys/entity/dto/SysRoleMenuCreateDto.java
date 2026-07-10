package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysRoleMenu;


/**
 * SysRoleMenuCreateDto 角色菜单关联创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRoleMenuCreateDto(
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        Long roleId,
        /* 菜单ID */
        @NotNull
        @Schema(description = "菜单ID")
        Long menuId
) {
    public SysRoleMenu toEntity() {
        SysRoleMenu entity = new SysRoleMenu();
        entity.setRoleId(roleId());
        entity.setMenuId(menuId());
        return entity;
    }
}