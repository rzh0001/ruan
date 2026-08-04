package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysRole;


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
        UUID id,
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
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysRole实体
     */
    public SysRole toEntity(SysRole existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setRoleName(this.roleName());
        existingEntity.setRoleCode(this.roleCode());
        existingEntity.setDescription(this.description());
        existingEntity.setDataScope(this.dataScope());
        existingEntity.setStatus(this.status());
        existingEntity.setSortOrder(this.sortOrder());
        return existingEntity;
    }
}