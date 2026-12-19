/** 会话可切换的部门选项（登录时随 LoginAccount 下发） */
export interface DeptScopeOption {
  deptId: string
  deptName?: string
  positionId?: string
  positionName?: string
  dataScope?: number
  /** 是否主部门 */
  primary?: boolean
  /** 是否当前会话选中的部门 */
  current?: boolean
}

/**
 * 登录账户信息
 */
export interface LoginAccount {
  id: string
  loginName: string
  nickname: string
  email: string
  mobile?: string
  avatar?: string
  deptId?: string
  deptName?: string
  positionId?: string
  realName?: string
  permissions: string[]
  roles: string[]
  /** 超级管理员标记（后端 admin 角色唯一来源；与 accountType 无关） */
  superAdmin?: boolean
  /** 账户类型（字典 sys_account_account_type）：1管理员 / 2普通用户 / 3部门管理员 / 4审计员 / 5访客 */
  accountType?: number
  /** 数据权限范围（合并后的最终值，方言层直接消费） */
  dataScope?: number
  /** 当前会话选中的部门ID */
  currentDeptId?: string
  /** 可切换部门列表（多于 1 项时展示切换入口） */
  availableDepts?: DeptScopeOption[]
  /** 合并后实际生效的数据权限范围（与 dataScope 一致，便于展示） */
  effectiveDataScope?: number
  /** 角色能级（sys_role.data_scope 最小值） */
  roleDataScope?: number
  /** CUSTOM(5) 档位下当前会话实际可见的部门ID集合（其余档位可能为空） */
  managedDeptIds?: string[]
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

/** 切换当前部门请求 */
export interface SwitchDeptReq {
  deptId: string
}

/**
 * 修改个人信息请求参数（个人设置页；未传字段保持原值）
 */
export interface ProfileUpdateReq {
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  realName?: string
}

/**
 * 修改密码请求参数（当前登录用户）
 */
export interface ChangePasswordReq {
  oldPassword: string
  newPassword: string
}

/**
 * 密码强度策略（后端 /api/public/password-policy 下发）
 * 字段与服务端 security.password.* 配置一一对应，前端据此实时校验，
 * 避免写死阈值导致与服务端校验不一致。
 */
export interface PasswordPolicy {
  minLength: number
  maxLength: number
  requireUpper: boolean
  requireLower: boolean
  requireDigit: boolean
  requireSpecial: boolean
  expireDays: number
  historyCount: number
  registerEnabled: boolean
}

/**
 * 登录响应数据
 */
export interface LoginRes {
  accessToken: string
  account: LoginAccount
  /**
   * 是否必须修改密码（首登/重置密码/密码过期时后端返回 true）。
   * true 时后端 MustChangePasswordInterceptor 只放行改密、账户信息、密码状态与登出接口，
   * 前端必须先引导改密，不能直接进入业务页面。
   */
  mustChangePassword?: boolean
}