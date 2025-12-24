package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysMenu;


/**
 * SysMenuUpdateDto 菜单更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysMenuUpdateDto(
        /* 菜单ID */
        @NotNull
        @Schema(description = "菜单ID")
        Long id,
        /* 菜单名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "菜单名称")
        String menuName,
        /* 菜单编码 */
        @Size(max = 100)
        @Schema(description = "菜单编码")
        String menuCode,
        /* 父菜单ID:0表示顶级菜单 */
        @Schema(description = "父菜单ID:0表示顶级菜单")
        Long parentId,
        /* 菜单类型：1目录，2菜单，3按钮 */
        @Schema(description = "菜单类型：1目录，2菜单，3按钮")
        Integer menuType,
        /* 路由路径 */
        @Size(max = 200)
        @Schema(description = "路由路径")
        String path,
        /* 组件路径 */
        @Size(max = 200)
        @Schema(description = "组件路径")
        String component,
        /* 重定向路径 */
        @Size(max = 200)
        @Schema(description = "重定向路径")
        String redirect,
        /* 图标 */
        @Size(max = 50)
        @Schema(description = "图标")
        String icon,
        /* 菜单标题 */
        @Size(max = 50)
        @Schema(description = "菜单标题")
        String title,
        /* 是否隐藏：1隐藏，0显示 */
        @Schema(description = "是否隐藏：1隐藏，0显示")
        Integer isHidden,
        /* 是否缓存：1缓存，0不缓存 */
        @Schema(description = "是否缓存：1缓存，0不缓存")
        Integer isCache,
        /* 是否固定：1固定，0不固定 */
        @Schema(description = "是否固定：1固定，0不固定")
        Integer isAffix,
        /* 权限标识 */
        @Size(max = 100)
        @Schema(description = "权限标识")
        String permissionCode,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysMenu实体
     */
    public SysMenu toEntity(SysMenu existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setMenuName(this.menuName());
        existingEntity.setMenuCode(this.menuCode());
        existingEntity.setParentId(this.parentId());
        existingEntity.setMenuType(this.menuType());
        existingEntity.setPath(this.path());
        existingEntity.setComponent(this.component());
        existingEntity.setRedirect(this.redirect());
        existingEntity.setIcon(this.icon());
        existingEntity.setTitle(this.title());
        existingEntity.setIsHidden(this.isHidden());
        existingEntity.setIsCache(this.isCache());
        existingEntity.setIsAffix(this.isAffix());
        existingEntity.setPermissionCode(this.permissionCode());
        existingEntity.setSortOrder(this.sortOrder());
        existingEntity.setStatus(this.status());
        return existingEntity;
    }
}