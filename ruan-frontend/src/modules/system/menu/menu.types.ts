import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 菜单实体类型 - 与后端SysMenu完全对应
 */
export interface SysMenu extends BaseEntity {
  /** 菜单ID */
  id: number  /** 菜单名称 */
  menuName: string  /** 菜单编码 */
  menuCode?: string  /** 父菜单ID */
  parentId?: number  /** 菜单类型 */
  menuType?: number  /** 路由路径 */
  path?: string  /** 组件路径 */
  component?: string  /** 重定向路径 */
  redirect?: string  /** 图标 */
  icon?: string  /** 菜单标题 */
  title?: string  /** 是否隐藏 */
  isHidden?: number  /** 是否缓存 */
  isCache?: number  /** 是否固定 */
  isAffix?: number  /** 权限标识 */
  permissionCode?: string  /** 显示顺序 */
  sortOrder?: number  /** 状态 */
  status?: number  /** 创建时间 */
  created?: string  /** 创建人 */
  createdBy?: number  /** 更新时间 */
  updated?: string  /** 更新人 */
  updatedBy?: number  /** 版本号 */
  version?: number}

/**
 * 菜单创建DTO
 */
export interface MenuCreateDto {
  /** 菜单名称 */
  menuName: string  /** 菜单编码 */
  menuCode?: string  /** 父菜单ID */
  parentId?: number  /** 菜单类型 */
  menuType?: number  /** 路由路径 */
  path?: string  /** 组件路径 */
  component?: string  /** 重定向路径 */
  redirect?: string  /** 图标 */
  icon?: string  /** 菜单标题 */
  title?: string  /** 是否隐藏 */
  isHidden?: number  /** 是否缓存 */
  isCache?: number  /** 是否固定 */
  isAffix?: number  /** 权限标识 */
  permissionCode?: string  /** 显示顺序 */
  sortOrder?: number  /** 状态 */
  status?: number}

/**
 * 菜单更新DTO
 */
export interface MenuUpdateDto extends MenuCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * 菜单查询DTO
 */
export interface MenuQueryDto extends BaseQuery {
  /** 菜单名称 */
  menuName?: string
  /** 菜单编码 */
  menuCode?: string
  /** 菜单标题 */
  title?: string
  /** 权限标识 */
  permissionCode?: string
  /** 状态 */
  status?: number
}

/**
 * 菜单视图对象
 */
export interface MenuVO extends SysMenu {
  // 可以在这里添加额外的显示字段
}

/**
 * 菜单树形视图对象
 */
export interface SysMenuTreeVO {
  /** 菜单ID */
  id: number
  /** 菜单名称 */
  menuName: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID */
  parentId?: number
  /** 菜单类型 */
  menuType?: number
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 图标 */
  icon?: string
  /** 菜单标题 */
  title?: string
  /** 是否隐藏 */
  isHidden?: number
  /** 是否缓存 */
  isCache?: number
  /** 是否固定 */
  isAffix?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
  /** 状态 */
  status?: number
  /** 子菜单列表 */
  children?: SysMenuTreeVO[]
}