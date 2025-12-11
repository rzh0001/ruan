# 菜单表设计

## 1. 表结构设计

### 1.1 表名: `sys_menu`

### 1.2 表说明
系统菜单表,用于存储系统的菜单和按钮权限信息,支持树形结构。

### 1.3 字段设计

| 字段名 | 类型 | 长度 | 允许NULL | 默认值 | 说明 |
|--------|------|------|----------|--------|------|
| id | BIGINT | - | NO | AUTO_INCREMENT | 主键ID |
| parent_id | BIGINT | - | NO | 0 | 父菜单ID (0表示根菜单) |
| menu_type | TINYINT | - | NO | 1 | 菜单类型 (1=菜单 2=按钮) |
| menu_name | VARCHAR | 50 | NO | - | 菜单名称 |
| permission | VARCHAR | 100 | YES | NULL | 权限标识 (如: user:add) |
| path | VARCHAR | 200 | YES | NULL | 路由地址 (如: /dashboard) |
| component_path | VARCHAR | 200 | YES | NULL | 组件路径 (如: /system/user) |
| icon | VARCHAR | 100 | YES | NULL | 菜单图标 (如: ri:user-line) |
| sort_order | INT | - | NO | 0 | 菜单排序 (数字越小越靠前) |
| external_link | VARCHAR | 500 | YES | NULL | 外部链接地址 |
| redirect_path | VARCHAR | 200 | YES | NULL | 激活路径 (重定向路径) |
| badge_text | VARCHAR | 50 | YES | NULL | 文本徽章 (如: New, Hot) |
| is_enabled | TINYINT | - | NO | 1 | 是否启用 (0=禁用 1=启用) |
| page_cache | TINYINT | - | NO | 0 | 页面缓存 (0=不缓存 1=缓存) |
| is_hidden | TINYINT | - | NO | 0 | 隐藏菜单 (0=显示 1=隐藏) |
| is_internal | TINYINT | - | NO | 1 | 是否内嵌 (0=外部 1=内嵌) |
| show_breadcrumb | TINYINT | - | NO | 1 | 显示微章 (0=不显示 1=显示) |
| fixed_tab | TINYINT | - | NO | 0 | 固定标签 (0=不固定 1=固定) |
| hide_breadcrumb | TINYINT | - | NO | 0 | 标签隐藏 (0=显示 1=隐藏) |
| fullscreen | TINYINT | - | NO | 0 | 全屏页面 (0=否 1=是) |
| role_codes | VARCHAR | 500 | YES | NULL | 角色权限 (多个用逗号分隔,如: R_SUPER,R_ADMIN) |
| created | DATETIME | - | NO | CURRENT_TIMESTAMP | 创建时间 |
| created_by | BIGINT | - | YES | NULL | 创建人ID |
| updated | DATETIME | - | NO | CURRENT_TIMESTAMP ON UPDATE | 更新时间 |
| updated_by | BIGINT | - | YES | NULL | 更新人ID |
| version | INT | - | NO | 0 | 乐观锁版本号 |

### 1.4 索引设计

```sql
-- 主键索引
PRIMARY KEY (id)

-- 父菜单ID索引 (用于查询子菜单)
INDEX idx_parent_id (parent_id)

-- 权限标识索引 (用于权限校验)
INDEX idx_permission (permission)

-- 菜单类型索引
INDEX idx_menu_type (menu_type)

-- 排序索引
INDEX idx_sort_order (sort_order)

-- 启用状态索引
INDEX idx_is_enabled (is_enabled)
```

## 2. 建表SQL

```sql
CREATE TABLE `sys_menu` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父菜单ID (0表示根菜单)',
  `menu_type` TINYINT NOT NULL DEFAULT 1 COMMENT '菜单类型 (1=菜单 2=按钮)',
  `menu_name` VARCHAR(50) NOT NULL COMMENT '菜单名称',
  `permission` VARCHAR(100) DEFAULT NULL COMMENT '权限标识 (如: user:add)',
  `path` VARCHAR(200) DEFAULT NULL COMMENT '路由地址 (如: /dashboard)',
  `component_path` VARCHAR(200) DEFAULT NULL COMMENT '组件路径 (如: /system/user)',
  `icon` VARCHAR(100) DEFAULT NULL COMMENT '菜单图标 (如: ri:user-line)',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '菜单排序 (数字越小越靠前)',
  `external_link` VARCHAR(500) DEFAULT NULL COMMENT '外部链接地址',
  `redirect_path` VARCHAR(200) DEFAULT NULL COMMENT '激活路径 (重定向路径)',
  `badge_text` VARCHAR(50) DEFAULT NULL COMMENT '文本徽章 (如: New, Hot)',
  `is_enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用 (0=禁用 1=启用)',
  `page_cache` TINYINT NOT NULL DEFAULT 0 COMMENT '页面缓存 (0=不缓存 1=缓存)',
  `is_hidden` TINYINT NOT NULL DEFAULT 0 COMMENT '隐藏菜单 (0=显示 1=隐藏)',
  `is_internal` TINYINT NOT NULL DEFAULT 1 COMMENT '是否内嵌 (0=外部 1=内嵌)',
  `show_breadcrumb` TINYINT NOT NULL DEFAULT 1 COMMENT '显示微章 (0=不显示 1=显示)',
  `fixed_tab` TINYINT NOT NULL DEFAULT 0 COMMENT '固定标签 (0=不固定 1=固定)',
  `hide_breadcrumb` TINYINT NOT NULL DEFAULT 0 COMMENT '标签隐藏 (0=显示 1=隐藏)',
  `fullscreen` TINYINT NOT NULL DEFAULT 0 COMMENT '全屏页面 (0=否 1=是)',
  `role_codes` VARCHAR(500) DEFAULT NULL COMMENT '角色权限 (多个用逗号分隔)',
  `created` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人ID',
  `updated` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` BIGINT DEFAULT NULL COMMENT '更新人ID',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  PRIMARY KEY (`id`),
  INDEX `idx_parent_id` (`parent_id`),
  INDEX `idx_permission` (`permission`),
  INDEX `idx_menu_type` (`menu_type`),
  INDEX `idx_sort_order` (`sort_order`),
  INDEX `idx_is_enabled` (`is_enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统菜单表';
```

## 3. 示例数据

```sql
-- 插入根菜单示例
INSERT INTO `sys_menu` (`parent_id`, `menu_type`, `menu_name`, `permission`, `path`, `icon`, `sort_order`, `is_enabled`) 
VALUES 
(0, 1, '系统管理', 'system', '/system', 'ri:settings-line', 100, 1),
(0, 1, '用户管理', 'user', '/user', 'ri:user-line', 90, 1);

-- 插入子菜单示例
INSERT INTO `sys_menu` (`parent_id`, `menu_type`, `menu_name`, `permission`, `path`, `component_path`, `icon`, `sort_order`, `is_enabled`) 
VALUES 
(1, 1, '菜单管理', 'system:sysMenu', '/system/sysMenu', '/system/sysMenu/index', 'ri:sysMenu-line', 10, 1),
(1, 1, '角色管理', 'system:role', '/system/role', '/system/role/index', 'ri:admin-line', 20, 1);

-- 插入按钮示例
INSERT INTO `sys_menu` (`parent_id`, `menu_type`, `menu_name`, `permission`, `sort_order`, `is_enabled`) 
VALUES 
(3, 2, '新增菜单', 'system:sysMenu:add', 10, 1),
(3, 2, '编辑菜单', 'system:sysMenu:edit', 20, 1),
(3, 2, '删除菜单', 'system:sysMenu:delete', 30, 1);
```

## 4. Java 实体类

```java
package com.ruanzh.module.system.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统菜单实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_menu")
public class SysMenu extends BaseEntity {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 父菜单ID (0表示根菜单)
     */
    private Long parentId;

    /**
     * 菜单类型 (1=菜单 2=按钮)
     */
    private Integer menuType;

    /**
     * 菜单名称
     */
    private String menuName;

    /**
     * 权限标识 (如: user:add)
     */
    private String permission;

    /**
     * 路由地址 (如: /dashboard)
     */
    private String path;

    /**
     * 组件路径 (如: /system/user)
     */
    private String componentPath;

    /**
     * 菜单图标 (如: ri:user-line)
     */
    private String icon;

    /**
     * 菜单排序 (数字越小越靠前)
     */
    private Integer sortOrder;

    /**
     * 外部链接地址
     */
    private String externalLink;

    /**
     * 激活路径 (重定向路径)
     */
    private String redirectPath;

    /**
     * 文本徽章 (如: New, Hot)
     */
    private String badgeText;

    /**
     * 是否启用 (0=禁用 1=启用)
     */
    private Integer isEnabled;

    /**
     * 页面缓存 (0=不缓存 1=缓存)
     */
    private Integer pageCache;

    /**
     * 隐藏菜单 (0=显示 1=隐藏)
     */
    private Integer isHidden;

    /**
     * 是否内嵌 (0=外部 1=内嵌)
     */
    private Integer isInternal;

    /**
     * 显示微章 (0=不显示 1=显示)
     */
    private Integer showBreadcrumb;

    /**
     * 固定标签 (0=不固定 1=固定)
     */
    private Integer fixedTab;

    /**
     * 标签隐藏 (0=显示 1=隐藏)
     */
    private Integer hideBreadcrumb;

    /**
     * 全屏页面 (0=否 1=是)
     */
    private Integer fullscreen;

    /**
     * 角色权限 (多个用逗号分隔)
     */
    private String roleCodes;
}
```

## 5. 菜单类型枚举

```java
package com.ruanzh.module.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 菜单类型枚举
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
@AllArgsConstructor
public enum MenuType {

    /**
     * 菜单
     */
    MENU(1, "菜单"),

    /**
     * 按钮
     */
    BUTTON(2, "按钮");

    private final Integer code;
    private final String desc;

    public static MenuType of(Integer code) {
        for (MenuType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
```

## 6. 设计说明

### 6.1 树形结构
- 使用 `parent_id` 字段实现树形结构
- `parent_id = 0` 表示根菜单
- 支持无限层级嵌套

### 6.2 菜单类型
- **菜单 (menu_type=1)**: 显示在导航栏的菜单项,有路由地址
- **按钮 (menu_type=2)**: 页面内的操作按钮,只有权限标识

### 6.3 权限控制
- `permission`: 权限标识,用于后端权限校验
- `role_codes`: 角色权限,支持多个角色 (逗号分隔)
- 建议权限标识格式: `模块:功能:操作` (如: `system:sysMenu:add`)

### 6.4 路由配置
- `path`: 前端路由地址
- `component_path`: 前端组件路径
- `redirect_path`: 激活路径/重定向路径
- `external_link`: 外部链接地址

### 6.5 显示控制
- `is_enabled`: 是否启用 (禁用后不显示)
- `is_hidden`: 是否隐藏 (隐藏但保留权限)
- `show_breadcrumb`: 是否显示面包屑
- `hide_breadcrumb`: 是否隐藏标签
- `fullscreen`: 是否全屏显示

### 6.6 缓存与固定
- `page_cache`: 页面缓存 (提升性能)
- `fixed_tab`: 固定标签 (不可关闭)

### 6.7 UI增强
- `icon`: 菜单图标 (支持 Remix Icon 等图标库)
- `badge_text`: 文本徽章 (如: New, Hot)
- `sort_order`: 排序字段 (数字越小越靠前)

## 7. 查询示例

### 7.1 查询所有启用的菜单 (树形结构)
```java
List<SysMenu> menus = menuMapper.selectListByQuery(
    QueryWrapper.create()
        .where(SYS_MENU.IS_ENABLED.eq(1))
        .orderBy(SYS_MENU.SORT_ORDER.asc())
);
```

### 7.2 查询指定父菜单的子菜单
```java
List<SysMenu> children = menuMapper.selectListByQuery(
    QueryWrapper.create()
        .where(SYS_MENU.PARENT_ID.eq(parentId))
        .and(SYS_MENU.IS_ENABLED.eq(1))
        .orderBy(SYS_MENU.SORT_ORDER.asc())
);
```

### 7.3 根据权限标识查询菜单
```java
SysMenu sysMenu = menuMapper.selectOneByQuery(
    QueryWrapper.create()
        .where(SYS_MENU.PERMISSION.eq("system:sysMenu:add"))
);
```

## 8. 前端对应字段映射

根据上传的图片,前端表单字段与数据库字段对应关系:

| 前端字段 | 数据库字段 | 说明 |
|---------|-----------|------|
| 菜单类型 | menu_type | 1=菜单, 2=按钮 |
| 菜单名称 | menu_name | 必填 |
| 路由地址 | path | 如: /dashboard |
| 权限标识 | permission | 如: User |
| 组件路径 | component_path | 如: /system/user |
| 图标 | icon | 如: ri:user-line |
| 角色权限 | role_codes | 如: R_SUPER |
| 菜单排序 | sort_order | 数字 |
| 外部链接 | external_link | URL |
| 激活路径 | redirect_path | 如: /system/user |
| 文本微章 | badge_text | 如: New, Hot |
| 是否启用 | is_enabled | 开关 |
| 页面缓存 | page_cache | 开关 |
| 隐藏菜单 | is_hidden | 开关 |
| 是否内嵌 | is_internal | 开关 |
| 显示微章 | show_breadcrumb | 开关 |
| 固定标签 | fixed_tab | 开关 |
| 标签隐藏 | hide_breadcrumb | 开关 |
| 全屏页面 | fullscreen | 开关 |

---

**文档版本**: 1.0  
**创建时间**: 2025-11-26  
**维护者**: ruanzh
