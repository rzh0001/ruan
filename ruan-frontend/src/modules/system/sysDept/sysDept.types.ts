import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 部门实体类型 - 与后端SysDept完全对应
 */
export interface SysDept extends BaseEntity {
  /** 部门ID */
  id: number  /** 部门名称 */
  deptName: string  /** 父部门ID */
  parentId?: number  /** 部门编码 */
  deptCode?: string  /** 部门层级 */
  deptLevel?: number  /** 部门路径 */
  deptPath?: string  /** 部门主管账户ID */
  leaderAccountId?: number  /** 联系电话 */
  phone?: string  /** 邮箱 */
  email?: string  /** 状态 */
  status?: number  /** 显示顺序 */
  sortOrder?: number  /** 创建时间 */
  created?: string  /** 创建人 */
  createdBy?: number  /** 更新时间 */
  updated?: string  /** 更新人 */
  updatedBy?: number  /** 版本号 */
  version?: number}

/**
 * 部门创建DTO
 */
export interface SysDeptCreateDto {
  /** 部门名称 */
  deptName: string  /** 父部门ID */
  parentId?: number  /** 部门编码 */
  deptCode?: string  /** 部门层级 */
  deptLevel?: number  /** 部门路径 */
  deptPath?: string  /** 部门主管账户ID */
  leaderAccountId?: number  /** 联系电话 */
  phone?: string  /** 邮箱 */
  email?: string  /** 状态 */
  status?: number  /** 显示顺序 */
  sortOrder?: number}

/**
 * 部门更新DTO
 */
export interface SysDeptUpdateDto extends SysDeptCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * 部门查询DTO
 */
export interface SysDeptQueryDto extends BaseQuery {
  /** 部门名称 */
  deptName?: string
  /** 部门编码 */
  deptCode?: string
  /** 状态 */
  status?: number
  /** 父部门ID - 用于查询指定部门下的子部门 */
  parentId?: number
}

/**
 * 部门视图对象
 */
export interface SysDeptVO extends SysDept {
  // 可以在这里添加额外的显示字段
}