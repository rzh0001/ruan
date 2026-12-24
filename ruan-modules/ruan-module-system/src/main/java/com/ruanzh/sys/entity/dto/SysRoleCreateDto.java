package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.constant.PermissionConstants;


/**
 * SysRoleCreateDto 角色创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysRoleCreateDto(
        /* 角色名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "角色名称")
        String roleName,
        /* 角色编码 */
        @Size(max = 50)
        @Schema(description = "角色编码")
        String roleCode,
        /* 角色作用域：system=系统角色，project=项目角色；不传默认 system */
        @Pattern(regexp = "system|project", message = "角色作用域只能是 system 或 project")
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
        Integer sortOrder
) {
    
    /**
     * 转换为实体对象
     * 
     * @return SysRole实体
     */
    public SysRole toEntity() {
        SysRole entity = new SysRole();
        entity.setRoleName(this.roleName());
        entity.setRoleCode(this.roleCode());
        entity.setScope(this.scope() == null || this.scope().isBlank()
                ? PermissionConstants.RoleScope.SYSTEM : this.scope().trim());
        entity.setDescription(this.description());
        entity.setDataScope(this.dataScope());
        entity.setStatus(this.status());
        entity.setSortOrder(this.sortOrder());
        return entity;
    }
}
