package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 菜单表 实体 (新权限系统结构)
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "菜单表")
@Table("sys_menu")
public class SysMenuNew extends BaseEntity {

    /**
     * 菜单ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "菜单ID")
    private Long id;

    /**
     * 菜单名称
     */
    @Schema(description = "菜单名称")
    private String menuName;

    /**
     * 菜单编码
     */
    @Schema(description = "菜单编码")
    private String menuCode;

    /**
     * 父菜单ID，0表示顶级菜单
     */
    @Schema(description = "父菜单ID，0表示顶级菜单")
    private Long parentId;

    /**
     * 菜单类型：1目录，2菜单，3按钮
     */
    @Schema(description = "菜单类型：1目录，2菜单，3按钮")
    private Integer menuType;

    /**
     * 路由路径
     */
    @Schema(description = "路由路径")
    private String path;

    /**
     * 组件路径
     */
    @Schema(description = "组件路径")
    private String component;

    /**
     * 重定向路径
     */
    @Schema(description = "重定向路径")
    private String redirect;

    /**
     * 图标
     */
    @Schema(description = "图标")
    private String icon;

    /**
     * 菜单标题
     */
    @Schema(description = "菜单标题")
    private String title;

    /**
     * 是否隐藏：1隐藏，0显示
     */
    @Schema(description = "是否隐藏：1隐藏，0显示")
    private Integer isHidden;

    /**
     * 是否缓存：1缓存，0不缓存
     */
    @Schema(description = "是否缓存：1缓存，0不缓存")
    private Integer isCache;

    /**
     * 是否固定：1固定，0不固定
     */
    @Schema(description = "是否固定：1固定，0不固定")
    private Integer isAffix;

    /**
     * 权限标识
     */
    @Schema(description = "权限标识")
    private String permissionCode;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 状态：1正常，0停用
     */
    @Schema(description = "状态：1正常，0停用")
    private Integer status;

    /**
     * 子菜单列表（非数据库字段，用于构建树形结构）
     */
    @Schema(description = "子菜单列表")
    private java.util.List<SysMenuNew> children;

    /**
     * 获取菜单类型枚举
     * 
     * @return 菜单类型枚举
     */
    public com.ruanzh.sys.enums.MenuTypeEnum getMenuTypeEnum() {
        return com.ruanzh.sys.enums.MenuTypeEnum.valueOf(this.menuType);
    }

    /**
     * 设置菜单类型
     * 
     * @param menuTypeEnum 菜单类型枚举
     */
    public void setMenuTypeEnum(com.ruanzh.sys.enums.MenuTypeEnum menuTypeEnum) {
        this.menuType = menuTypeEnum != null ? menuTypeEnum.getValue() : null;
    }

    /**
     * 判断是否为顶级菜单
     * 
     * @return true if 顶级菜单
     */
    public boolean isTopLevel() {
        return this.parentId == null || this.parentId.equals(0L);
    }

    /**
     * 判断是否为目录
     * 
     * @return true if 目录
     */
    public boolean isDirectory() {
        return com.ruanzh.sys.enums.MenuTypeEnum.DIRECTORY.getValue().equals(this.menuType);
    }

    /**
     * 判断是否为菜单
     * 
     * @return true if 菜单
     */
    public boolean isMenu() {
        return com.ruanzh.sys.enums.MenuTypeEnum.MENU.getValue().equals(this.menuType);
    }

    /**
     * 判断是否为按钮
     * 
     * @return true if 按钮
     */
    public boolean isButton() {
        return com.ruanzh.sys.enums.MenuTypeEnum.BUTTON.getValue().equals(this.menuType);
    }

    /**
     * 判断是否隐藏
     * 
     * @return true if 隐藏
     */
    public boolean isHidden() {
        return Integer.valueOf(1).equals(this.isHidden);
    }

    /**
     * 判断是否启用缓存
     * 
     * @return true if 启用缓存
     */
    public boolean isCacheEnabled() {
        return Integer.valueOf(1).equals(this.isCache);
    }

    /**
     * 判断是否固定
     * 
     * @return true if 固定
     */
    public boolean isFixed() {
        return Integer.valueOf(1).equals(this.isAffix);
    }

    /**
     * 添加子菜单
     * 
     * @param child 子菜单
     */
    public void addChild(SysMenuNew child) {
        if (this.children == null) {
            this.children = new java.util.ArrayList<>();
        }
        this.children.add(child);
    }

    /**
     * 获取所有子菜单（递归）
     * 
     * @return 所有子菜单列表
     */
    public java.util.List<SysMenuNew> getAllChildren() {
        java.util.List<SysMenuNew> allChildren = new java.util.ArrayList<>();
        if (this.children != null) {
            for (SysMenuNew child : this.children) {
                allChildren.add(child);
                allChildren.addAll(child.getAllChildren());
            }
        }
        return allChildren;
    }

}