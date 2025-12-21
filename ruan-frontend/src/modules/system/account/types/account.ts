import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 系统账户实体类型 - 与后端SysAccount完全对应
 */
export interface SysAccount extends BaseEntity {
  /** 登录账号 */
  loginName: string
  /** 密码 */
  password?: string
  /** 账户类型 */
  accountType: number
  /** 昵称 */
  nickname?: string
  /** 手机电话 */
  mobile?: string
  /** 邮件 */
  email?: string
  /** 账户头像 */
  avatar?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 数据状态 */
  status: number
  /** 备注 */
  remark?: string
  /** 激活链接 */
  activationToken?: string
  /** 过期时间 */
  activationExpired?: string
  /** 激活时间 */
  activationDate?: string
  /** 所属部门ID */
  deptId?: number
  /** 职位ID */
  positionId?: number
  /** 真实姓名 */
  realName?: string
  /** 是否部门主管：1是，0否 */
  isDeptLeader?: number
}

/**
 * 系统账户查询参数 - 与后端SysAccountQueryDto完全对应
 */
export interface SysAccountQueryDto extends BaseQuery {
  /** 登录账号 - 模糊查询 */
  loginName?: string
  /** 昵称 - 模糊查询 */
  nickname?: string
  /** 真实姓名 - 模糊查询 */
  realName?: string
  /** 邮箱 - 模糊查询 */
  email?: string
  /** 账户状态 - 智能范围查询 */
  status?: number[]
  /** 部门ID - 智能范围查询 */
  deptId?: number[]
  /** 创建时间 - 智能区间查询 */
  created?: [string?, string?]
  /** 更新时间 - 智能区间查询 */
  updated?: [string?, string?]
  /** 是否有邮箱 - 非空查询 */
  hasEmail?: boolean
  /** 是否已删除 - 空值查询 */
  isDeleted?: boolean
}

/**
 * 系统账户创建DTO - 与后端SysAccountCreateDto完全对应
 */
export interface SysAccountCreateDto {
  /** 登录账号 */
  loginName: string
  /** 密码 */
  password?: string
  /** 账户类型 */
  accountType: number
  /** 昵称 */
  nickname?: string
  /** 手机电话 */
  mobile?: string
  /** 邮件 */
  email?: string
  /** 账户头像 */
  avatar?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 数据状态 */
  status: number
  /** 备注 */
  remark?: string
  /** 激活链接 */
  activationToken?: string
  /** 过期时间 */
  activationExpired?: string
  /** 激活时间 */
  activationDate?: string
  /** 所属部门ID */
  deptId?: number
  /** 职位ID */
  positionId?: number
  /** 真实姓名 */
  realName?: string
  /** 是否部门主管：1是，0否 */
  isDeptLeader?: number
}

/**
 * 系统账户更新DTO - 与后端SysAccountUpdateDto完全对应
 */
export interface SysAccountUpdateDto {
  /** 主键 */
  id: number
  /** 登录账号 */
  loginName: string
  /** 密码 */
  password?: string
  /** 账户类型 */
  accountType: number
  /** 昵称 */
  nickname?: string
  /** 手机电话 */
  mobile?: string
  /** 邮件 */
  email?: string
  /** 账户头像 */
  avatar?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 数据状态 */
  status: number
  /** 备注 */
  remark?: string
  /** 激活链接 */
  activationToken?: string
  /** 过期时间 */
  activationExpired?: string
  /** 激活时间 */
  activationDate?: string
  /** 所属部门ID */
  deptId?: number
  /** 职位ID */
  positionId?: number
  /** 真实姓名 */
  realName?: string
  /** 是否部门主管：1是，0否 */
  isDeptLeader?: number
  /** 乐观锁版本号 */
  version: number
}

/**
 * 系统账户视图对象 - 用于前端展示
 */
export interface SysAccountVO extends SysAccount {
  /** 状态描述 */
  statusDesc?: string
  /** 部门名称 */
  deptName?: string
  /** 职位名称 */
  positionName?: string
  /** 角色名称列表 */
  roleNames?: string[]
  /** 最后登录时间 */
  lastLoginTime?: string
}