import type { BaseEntity, BaseQuery } from '@/modules/commons/types/api'

/**
 * 系统账户视图对象 - 与后端Record完全对应
 */
export interface SysAccountVO extends BaseEntity {
  loginName: string
  password?: string
  accountType: number
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  dataScope?: number
  status: number
  remark?: string
  activationToken?: string
  activationExpired?: string
  activationDate?: string
  deptId?: number
  positionId?: number
  realName?: string
  isDeptLeader?: number
}

/**
 * 系统账户创建DTO - 与后端Record完全对应
 */
export interface SysAccountCreateDto {
  loginName: string
  password?: string
  accountType: number
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  dataScope?: number
  status: number
  remark?: string
  activationToken?: string
  activationExpired?: string
  activationDate?: string
  deptId?: number
  positionId?: number
  realName?: string
  isDeptLeader?: number
}

/**
 * 系统账户更新DTO - 与后端Record完全对应
 */
export interface SysAccountUpdateDto {
  id: number
  loginName: string
  password?: string
  accountType: number
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  dataScope?: number
  status: number
  remark?: string
  activationToken?: string
  activationExpired?: string
  activationDate?: string
  deptId?: number
  positionId?: number
  realName?: string
  isDeptLeader?: number
}

/**
 * 系统账户查询DTO
 */
export interface SysAccountQueryDto extends BaseQuery {
  loginName?: string
  nickname?: string
  realName?: string
  status?: number
  deptId?: number
  accountType?: number
}

/**
 * 账户状态枚举
 */
export enum AccountStatus {
  DISABLED = 0,
  ENABLED = 1,
  LOCKED = 2
}

/**
 * 账户类型枚举
 */
export enum AccountType {
  ADMIN = 1,
  USER = 2
}

/**
 * 数据权限范围枚举
 */
export enum DataScope {
  ALL = 1,      // 全部数据
  DEPT = 2,     // 部门数据
  PERSONAL = 3  // 个人数据
}