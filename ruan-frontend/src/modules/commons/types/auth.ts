/**
 * 登录账户信息
 */
export interface LoginAccount {
  id: number
  loginName: string
  nickname: string
  email: string
  avatar?: string
  deptId?: number
  positionId?: number
  realName?: string
  permissions: string[]
  roles: string[]
}

/**
 * 登录请求参数
 */
export interface LoginByPasswordReq {
  loginName: string
  password: string
}

/**
 * 邮箱登录请求参数
 */
export interface LoginByEmailReq {
  email: string
  verificationCode: string
}

/**
 * 注册请求参数
 */
export interface RegisterReq {
  loginName: string
  password: string
  email: string
  nickname?: string
}

/**
 * 登录响应数据
 */
export interface LoginRes {
  accessToken: string
  account: LoginAccount
}