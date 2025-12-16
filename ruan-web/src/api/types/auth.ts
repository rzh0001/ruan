/**
 * 认证相关类型定义
 */

/** 登录请求参数 */
export interface LoginByPasswordReq {
  /** 登录名 */
  loginName: string
  /** 密码 */
  password: string
}

/** 邮箱登录请求参数 */
export interface LoginByEmailReq {
  /** 邮箱 */
  email: string
  /** 验证码 */
  code: string
}

/** 注册请求参数 */
export interface RegisterReq {
  /** 登录名 */
  loginName: string
  /** 密码 */
  password: string
  /** 邮箱 */
  email: string
  /** 昵称 */
  nickname?: string
}

/** 登录响应数据 */
export interface LoginRes {
  /** 访问令牌 */
  accessToken: string
  /** 刷新令牌 */
  refreshToken?: string
  /** 用户信息 */
  userInfo: UserInfo
}

/** 用户信息 */
export interface UserInfo {
  /** 用户ID */
  id: number
  /** 登录名 */
  loginName: string
  /** 昵称 */
  nickname: string
  /** 邮箱 */
  email: string
  /** 头像 */
  avatar?: string
  /** 角色列表 */
  roles: string[]
  /** 权限列表 */
  permissions: string[]
  /** 最后登录时间 */
  lastLoginTime?: string
  /** 最后登录IP */
  lastLoginIp?: string
  /** 部门ID */
  deptId?: number
  /** 部门名称 */
  deptName?: string
  /** 职位ID */
  positionId?: number
  /** 职位名称 */
  positionName?: string
}