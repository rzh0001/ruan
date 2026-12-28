package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.sys.entity.SysMenu;

/**
 * 菜单表创建DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "菜单表创建DTO")
public record SysMenuCreateDto(

    @NotNull(message = "归属应用不能为空")
    @Schema(description = "归属应用ID")
    UUID appId,

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过50个字符")
    @Schema(description = "菜单名称")
    String menuName,
    
    @Size(max = 100, message = "菜单编码长度不能超过100个字符")
    @Schema(description = "菜单编码")
    String menuCode,
    
    @Schema(description = "上级菜单")
    UUID parentId,
    
    @Schema(description = "菜单类型")
    Integer menuType,
    
    @Size(max = 200, message = "路由路径长度不能超过200个字符")
    @Schema(description = "路由路径")
    String path,
    
    @Size(max = 200, message = "组件路径长度不能超过200个字符")
    @Schema(description = "组件路径")
    String component,
    
    @Size(max = 200, message = "重定向路径长度不能超过200个字符")
    @Schema(description = "重定向路径")
    String redirect,
    
    @Size(max = 50, message = "图标长度不能超过50个字符")
    @Schema(description = "图标")
    String icon,
    
    @Size(max = 50, message = "菜单标题长度不能超过50个字符")
    @Schema(description = "菜单标题")
    String title,
    
    @Schema(description = "是否隐藏")
    Integer isHidden,
    
    @Schema(description = "是否缓存")
    Integer isCache,
    
    @Schema(description = "是否固定")
    Integer isAffix,
    
    @Size(max = 100, message = "权限标识长度不能超过100个字符")
    @Schema(description = "权限标识")
    String permissionCode,
    
    @Schema(description = "显示顺序")
    Integer sortOrder
) {
    
    /**
     * 转换为实体对象
     * 
     * @return SysMenu实体
     */
    public SysMenu toEntity() {
        SysMenu entity = new SysMenu();
        entity.setAppId(this.appId());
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
        return entity;
    }
}
