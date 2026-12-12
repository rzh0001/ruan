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
  avatar?: string
  deptId?: string
  deptName?: string
  positionId?: string
  realName?: string
  permissions: string[]
  roles: string[]
  /** 超级管理员标记（后端 admin 角色 / accountType=1 时置位） */
  superAdmin?: boolean
  /** 账户类型：1=超级管理员 */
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
 * 登录响应数据
 */
export interface LoginRes {
  accessToken: string
  account: LoginAccount
}