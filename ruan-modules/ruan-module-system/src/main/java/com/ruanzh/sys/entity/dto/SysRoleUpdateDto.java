package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * SysRoleUpdateDto 角色更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRoleUpdateDto(
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        Long id,
        /* 角色名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "角色名称")
        String roleName,
        /* 角色编码 */
        @Size(max = 50)
        @Schema(description = "角色编码")
        String roleCode,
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
        Integer sortOrder
) {
}