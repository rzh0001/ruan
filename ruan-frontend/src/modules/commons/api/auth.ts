import { apiClient } from '../lib/api/client'
import type { 
  LoginByPasswordReq, 
  LoginByEmailReq, 
  RegisterReq, 
  LoginRes,
  LoginAccount 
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
    apiClient.post<LoginRes>('/api/auth/loginByEmail', data),
  
  /**
   * 用户注册
   */
  register: (data: RegisterReq) => 
    apiClient.post<boolean>('/api/auth/register', data),
  
  /**
   * 用户登出
   */
  logout: () => 
    apiClient.post<string>('/api/auth/logout'),
  
  /**
   * 获取当前用户信息
   */
  getUserInfo: () => 
    apiClient.get<LoginAccount>('/api/auth/accountInfo'),
  
  /**
   * 检查登录状态
   */
  checkLogin: () => 
    apiClient.get<boolean>('/api/auth/check'),
  
  /**
   * 激活账户
   */
  activate: (token: string) => 
    apiClient.get<string>(`/api/auth/activate/${token}`),
}