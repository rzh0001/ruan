package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysRoleMenu;


/**
 * SysRoleMenuUpdateDto 角色菜单关联更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRoleMenuUpdateDto(
        /* ID */
        @NotNull
        @Schema(description = "ID")
        UUID id,
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        UUID roleId,
        /* 菜单ID */
        @NotNull
        @Schema(description = "菜单ID")
        UUID menuId) {
    public SysRoleMenu toEntity() {
        SysRoleMenu entity = new SysRoleMenu();
        entity.setId(id());
        entity.setRoleId(roleId());
        entity.setMenuId(menuId());
        return entity;
    }
}