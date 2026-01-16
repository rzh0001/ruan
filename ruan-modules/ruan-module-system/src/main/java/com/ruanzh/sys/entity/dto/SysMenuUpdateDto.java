package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.sys.entity.SysMenu;

/**
 * 菜单表更新DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "菜单表更新DTO")
public record SysMenuUpdateDto(
    
    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    Long id,
    
    @NotNull(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过50个字符")
    @Schema(description = "菜单名称")
    String menuName,
    
    @NotNull(message = "菜单编码不能为空")
    @Size(max = 100, message = "菜单编码长度不能超过100个字符")
    @Schema(description = "菜单编码")
    String menuCode,
    
    @Schema(description = "上级菜单")
    Long parentId,
    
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
    Integer sortOrder,
    
    @Schema(description = "状态")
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
