import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 菜单表 实体类型
 */
export interface SysMenu extends BaseEntity {
  /** 菜单名称 */
  menuName: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: number
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType?: number
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 重定向路径 */
  redirect?: string
  /** 图标 */
  icon?: string
  /** 菜单标题 */
  title?: string
  /** 是否隐藏：1隐藏，0显示 */
  isHidden?: number
  /** 是否缓存：1缓存，0不缓存 */
  isCache?: number
  /** 是否固定：1固定，0不固定 */
  isAffix?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 菜单表 创建DTO
 */
export interface SysMenuCreateDto {
  /** 菜单名称 */
  menuName: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: number
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType?: number
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 重定向路径 */
  redirect?: string
  /** 图标 */
  icon?: string
  /** 菜单标题 */
  title?: string
  /** 是否隐藏：1隐藏，0显示 */
  isHidden?: number
  /** 是否缓存：1缓存，0不缓存 */
  isCache?: number
  /** 是否固定：1固定，0不固定 */
  isAffix?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 菜单表 树形VO
 */
export interface SysMenuTreeVO extends SysMenu {
  /** 子菜单 */
  children?: SysMenuTreeVO[]
}

/**
 * 菜单表 更新DTO
 */
export interface SysMenuUpdateDto extends SysMenuCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * 菜单表 查询DTO
 */
export interface SysMenuQueryDto extends BaseQuery {
  /** 菜单名称 */
  menuName?: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: number
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType?: number
  /** 菜单标题 */
  title?: string
  /** 权限标识 */
  permissionCode?: string
  /** 状态：1正常，0停用 */
  status?: number
}