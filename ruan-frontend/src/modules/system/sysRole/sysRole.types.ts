import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 角色实体类型 - 与后端SysRole完全对应
 */
export interface SysRole extends BaseEntity {
  /** 角色ID */
  id: number  /** 角色名称 */
  roleName: string  /** 角色编码 */
  roleCode?: string  /** 角色描述 */
  description?: string  /** 数据权限范围：1全部，2本部门及下级，3本部门，4仅本人 */
  dataScope?: number  /** 状态：1正常，0停用 */
  status?: number  /** 显示顺序 */
  sortOrder?: number  /** 创建时间 */
  created?: string  /** 创建人 */
  createdBy?: number  /** 更新时间 */
  updated?: string  /** 更新人 */
  updatedBy?: number  /** 版本号 */
  version?: number}

/**
 * 角色创建DTO
 */
export interface SysRoleCreateDto {
  /** 角色名称 */
  roleName: string  /** 角色编码 */
  roleCode?: string  /** 角色描述 */
  description?: string  /** 数据权限范围：1全部，2本部门及下级，3本部门，4仅本人 */
  dataScope?: number  /** 状态：1正常，0停用 */
  status?: number  /** 显示顺序 */
  sortOrder?: number}

/**
 * 角色更新DTO
 */
export interface SysRoleUpdateDto extends SysRoleCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * 角色查询DTO
 */
export interface SysRoleQueryDto extends BaseQuery {
  /** 角色名称 */
  roleName?: string
  /** 角色编码 */
  roleCode?: string
  /** 状态 */
  status?: number
}

/**
 * 角色视图对象
 */
export interface SysRoleVO extends SysRole {
  // 可以在这里添加额外的显示字段
}