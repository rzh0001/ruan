import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 账户实体类型 - 与后端SysAccount完全对应
 */
export interface SysAccount extends BaseEntity {
  /** 主键 */
  id: number
  /** 登录账号 */
  loginName: string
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
  /** 是否部门主管 */
  isDeptLeader?: number
}

/**
 * 账户创建DTO
 */
export interface AccountCreateDto {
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
  /** 是否部门主管 */
  isDeptLeader?: number
}

/**
 * 账户更新DTO
 */
export interface AccountUpdateDto extends AccountCreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * 账户查询DTO
 */
export interface AccountQueryDto extends BaseQuery {
  /** 登录账号 */
  loginName?: string
  /** 账户类型 */
  accountType?: number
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
  status?: number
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
  /** 是否部门主管 */
  isDeptLeader?: number
}

/**
 * 账户视图对象
 */
export interface AccountVO extends SysAccount {
  // 可以在这里添加额外的显示字段
}

