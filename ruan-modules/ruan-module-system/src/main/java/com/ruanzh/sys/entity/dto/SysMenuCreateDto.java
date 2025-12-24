package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysMenu;


/**
 * SysMenuCreateDto 菜单创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysMenuCreateDto(
        /* 菜单名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "菜单名称")
        String menuName,
        /* 菜单编码 */
        @Size(max = 100)
        @Schema(description = "菜单编码")
        String menuCode,
        /* 父菜单ID，0表示顶级菜单 */
        @Schema(description = "父菜单ID，0表示顶级菜单")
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
     * @return SysMenu实体
     */
    public SysMenu toEntity() {
        SysMenu entity = new SysMenu();
        entity.setMenuName(this.menuName());
        entity.setMenuCode(this.menuCode());
        entity.setParentId(this.parentId());
        entity.setMenuType(this.menuType());
        entity.setPath(this.path());
        entity.setComponent(this.component());
        entity.setRedirect(this.redirect());
        entity.setIcon(this.icon());
        entity.setTitle(this.title());
        entity.setIsHidden(this.isHidden());
        entity.setIsCache(this.isCache());
        entity.setIsAffix(this.isAffix());
        entity.setPermissionCode(this.permissionCode());
        entity.setSortOrder(this.sortOrder());
        entity.setStatus(this.status());
        return entity;
    }
}