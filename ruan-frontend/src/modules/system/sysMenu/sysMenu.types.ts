import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 菜单表 实体类型
 */
export interface SysMenu extends BaseEntity {
  /** 菜单名称 */
  menuName: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: string | null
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
  /** 是否隐藏：1隐藏，0显示 */
  isHidden?: number
  /** 是否缓存：1缓存，0不缓存 */
  isCache?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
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
  parentId?: string | null
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType: number
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 重定向路径 */
  redirect?: string
  /** 图标 */
  icon: string
  /** 是否隐藏：1隐藏，0显示 */
  isHidden?: number
  /** 是否缓存：1缓存，0不缓存 */
  isCache?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 菜单表 更新DTO
 */
export interface SysMenuUpdateDto extends SysMenuCreateDto {
  /** ID */
  id: string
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
  parentId?: string | null
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType?: number
  /** 权限标识 */
  permissionCode?: string
}

/**
 * 菜单表 树形结构VO
 */
export interface SysMenuTreeVO extends SysMenu {
  /** 子节点列表 */
  children?: SysMenuTreeVO[]
}
