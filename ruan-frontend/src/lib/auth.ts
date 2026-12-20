import { apiClient } from './client'
import type { 
  LoginByPasswordReq, 
  LoginByEmailReq, 
  RegisterReq, 
  LoginRes,
  LoginAccount,
  SwitchDeptReq,
  ProfileUpdateReq,
  ChangePasswordReq,
  PasswordPolicy
} from '../types/auth'

export const authApi = {
  /**
   * 用户名密码登录
   */
  login: (data: LoginByPasswordReq) => 
    apiClient.post<LoginRes>('/api/auth/login', data),
  
  /**
   * 邮箱验证码登录
   */
  loginByEmail: (data: LoginByEmailReq) => 
    apiClient.post<LoginRes>('/api/auth/login-by-email', data),
  
  /**
   * 用户注册
   */
  register: (data: RegisterReq) => 
    apiClient.post<boolean>('/api/auth/register', data),
  
  /**
   * 用户登出
   */
  /**
   * 用户登出。显式传入 token：调用方可能在清理本地会话时尚未移除 localStorage，
   * 也可能在 401 处理后已清空；显式 token 保证后端会话一定收到失效请求。
   */
  logout: (token?: string) => {
    const headers: Record<string, string> = {}
    if (token) {
      headers.Authorization = `Bearer ${token}`
      headers.token = token
    }
    return apiClient.post<string>('/api/auth/logout', undefined, { headers })
  },
  
  /**
   * 获取当前用户信息
   */
  getUserInfo: () => 
    apiClient.get<LoginAccount>('/api/auth/account-info'),
  
  /**
   * 会话级切换当前部门（重算数据权限）
   */
  switchDept: (data: SwitchDeptReq) =>
    apiClient.post<LoginAccount>('/api/auth/switch-dept', data),

  /**
   * 修改当前登录用户的个人信息
   */
  updateProfile: (data: ProfileUpdateReq) =>
    apiClient.put<LoginAccount>('/api/auth/profile', data),

  /**
   * 修改当前登录用户的密码（需原密码）
   */
  changePassword: (data: ChangePasswordReq) =>
    apiClient.post<string>('/api/auth/change-password', data),

  /**
   * 检查登录状态
   */
  checkLogin: () => 
    apiClient.get<boolean>('/api/auth/check'),
  
  /**
   * 激活账户（GET /api/auth/activate/{token}，公开接口）
   */
  activate: (token: string) => 
    apiClient.get<string>(`/api/auth/activate/${encodeURIComponent(token)}`),

  /**
   * 获取密码强度策略（公开接口，无需登录）
   */
  getPasswordPolicy: () =>
    apiClient.get<PasswordPolicy>('/api/public/password-policy'),
}