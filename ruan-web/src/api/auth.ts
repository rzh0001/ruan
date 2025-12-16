/**
 * 认证相关API接口
 */
import type { LoginByPasswordReq, LoginByEmailReq, RegisterReq, LoginRes } from './types/auth'
import type { ApiResponse } from './types/common'
import { request } from '@/utils/request'

/**
 * 用户注册
 * @param data 注册信息
 */
export const register = (data: RegisterReq): Promise<ApiResponse<boolean>> => {
  return request.post('/api/auth/register', data)
}

/**
 * 账户激活
 * @param token 激活令牌
 */
export const activate = (token: string): Promise<ApiResponse<string>> => {
  return request.get(`/api/auth/activate/${token}`)
}

/**
 * 用户名密码登录
 * @param data 登录信息
 */
export const login = (data: LoginByPasswordReq): Promise<ApiResponse<LoginRes>> => {
  return request.post('/api/auth/login', data)
}

/**
 * 邮箱验证码登录
 * @param data 登录信息
 */
export const loginByEmail = (data: LoginByEmailReq): Promise<ApiResponse<LoginRes>> => {
  return request.post('/api/auth/loginByEmail', data)
}

/**
 * 退出登录
 */
export const logout = (): Promise<ApiResponse<void>> => {
  return request.post('/api/auth/logout')
}

/**
 * 获取当前用户信息
 */
export const getCurrentUser = (): Promise<ApiResponse<LoginRes['userInfo']>> => {
  return request.get('/api/auth/userinfo')
}