/**
 * 账户管理API接口
 */
import type { SysAccount, AccountQueryParams } from '@/api/types/system'
import type { ApiResponse, PageResponse } from '@/api/types/common'
import { request } from '@/utils/request'

/**
 * 分页查询账户列表
 * @param params 查询参数
 */
export const getAccountList = (params: AccountQueryParams): Promise<ApiResponse<PageResponse<SysAccount>>> => {
  return request.get('/api/sysAccount', { params })
}

/**
 * 根据ID获取账户详情
 * @param id 账户ID
 */
export const getAccountById = (id: number): Promise<ApiResponse<SysAccount>> => {
  return request.get(`/api/sysAccount/${id}`)
}

/**
 * 新增账户
 * @param data 账户信息
 */
export const createAccount = (data: SysAccount): Promise<ApiResponse<boolean>> => {
  return request.post('/api/sysAccount', data)
}

/**
 * 更新账户
 * @param data 账户信息
 */
export const updateAccount = (data: SysAccount): Promise<ApiResponse<boolean>> => {
  return request.put('/api/sysAccount', data)
}

/**
 * 删除账户
 * @param id 账户ID
 */
export const deleteAccount = (id: number): Promise<ApiResponse<boolean>> => {
  return request.delete(`/api/sysAccount/${id}`)
}

/**
 * 批量删除账户
 * @param ids 账户ID数组
 */
export const batchDeleteAccount = (ids: number[]): Promise<ApiResponse<boolean>> => {
  return request.delete('/api/system/account/batch', { data: { ids } })
}

/**
 * 重置账户密码
 * @param id 账户ID
 * @param newPassword 新密码
 */
export const resetPassword = (id: number, newPassword: string): Promise<ApiResponse<boolean>> => {
  return request.put(`/api/system/account/${id}/password`, { newPassword })
}

/**
 * 启用/禁用账户
 * @param id 账户ID
 * @param status 状态：1-启用 0-禁用
 */
export const changeAccountStatus = (id: number, status: number): Promise<ApiResponse<boolean>> => {
  return request.put(`/api/system/account/${id}/status`, { status })
}

/**
 * 获取账户的角色列表
 * @param id 账户ID
 */
export const getAccountRoles = (id: number): Promise<ApiResponse<number[]>> => {
  return request.get(`/api/system/account/${id}/roles`)
}

/**
 * 分配账户角色
 * @param id 账户ID
 * @param roleIds 角色ID数组
 */
export const assignAccountRoles = (id: number, roleIds: number[]): Promise<ApiResponse<boolean>> => {
  return request.put(`/api/system/account/${id}/roles`, { roleIds })
}