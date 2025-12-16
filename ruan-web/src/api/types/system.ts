/**
 * 系统管理相关类型定义
 */
import type { PageRequest, TreeNode } from './common'

/** 账户信息 */
export interface SysAccount {
  /** 账户ID */
  id?: number
  /** 登录名 */
  loginName: string
  /** 昵称 */
  nickname: string
  /** 邮箱 */
  email: string
  /** 密码 */
  password?: string
  /** 头像 */
  avatar?: string
  /** 状态：0-未激活 1-正常 2-禁用 */
  status: number
  /** 账户类型：1-管理员 2-普通用户 */
  accountType: number
  /** 部门ID */
  deptId?: number
  /** 职位ID */
  positionId?: number
  /** 创建时间 */
  createTime?: string
  /** 更新时间 */
  updateTime?: string
}

/** 角色信息 */
export interface SysRole {
  /** 角色ID */
  id?: number
  /** 角色名称 */
  roleName: string
  /** 角色标识 */
  roleKey: string
  /** 角色描述 */
  description?: string
  /** 排序 */
  sort: number
  /** 状态：1-正常 0-禁用 */
  status: number
  /** 数据权限范围 */
  dataScope: number
  /** 创建时间 */
  createTime?: string
}

/** 部门信息 */
export interface SysDept {
  /** 部门ID */
  id?: number
  /** 父部门ID */
  parentId: number
  /** 部门名称 */
  deptName: string
  /** 部门编码 */
  deptCode?: string
  /** 负责人 */
  leader?: string
  /** 联系电话 */
  phone?: string
  /** 邮箱 */
  email?: string
  /** 排序 */
  sort: number
  /** 状态：1-正常 0-禁用 */
  status: number
  /** 创建时间 */
  createTime?: string
}

/** 菜单信息 */
export interface SysMenu extends TreeNode {
  /** 菜单ID */
  id: number
  /** 父菜单ID */
  parentId: number
  /** 菜单名称 */
  menuName: string
  /** 菜单类型：M-目录 C-菜单 F-按钮 */
  menuType: string
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 权限标识 */
  permission?: string
  /** 菜单图标 */
  icon?: string
  /** 排序 */
  sort: number
  /** 状态：1-显示 0-隐藏 */
  visible: number
  /** 是否缓存：1-缓存 0-不缓存 */
  isCache: number
  /** 是否外链：1-是 0-否 */
  isFrame: number
}

/** 权限信息 */
export interface SysPermission {
  /** 权限ID */
  id?: number
  /** 权限名称 */
  permissionName: string
  /** 权限标识 */
  permissionKey: string
  /** 权限类型 */
  permissionType: string
  /** 资源路径 */
  resourcePath?: string
  /** 描述 */
  description?: string
  /** 状态：1-正常 0-禁用 */
  status: number
  /** 创建时间 */
  createTime?: string
}

/** 账户查询参数 */
export interface AccountQueryParams extends PageRequest {
  /** 登录名 */
  loginName?: string
  /** 昵称 */
  nickname?: string
  /** 邮箱 */
  email?: string
  /** 状态 */
  status?: number
  /** 部门ID */
  deptId?: number
}

/** 角色查询参数 */
export interface RoleQueryParams extends PageRequest {
  /** 角色名称 */
  roleName?: string
  /** 角色标识 */
  roleKey?: string
  /** 状态 */
  status?: number
}

/** 部门查询参数 */
export interface DeptQueryParams {
  /** 部门名称 */
  deptName?: string
  /** 状态 */
  status?: number
}

/** 菜单查询参数 */
export interface MenuQueryParams {
  /** 菜单名称 */
  menuName?: string
  /** 状态 */
  visible?: number
}