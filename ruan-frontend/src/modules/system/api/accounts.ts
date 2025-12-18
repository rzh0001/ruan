import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysAccountQueryDto } from '../types/account'

// API响应类型
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
}

// 分页响应类型
export interface PageResponse<T> {
  records: T[]
  total: number
  current: number
  size: number
}

// 账户VO类型 - 与后端Record完全对应
export interface SysAccountVO {
  id: number
  loginName: string
  password?: string
  accountType: number
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  dataScope?: number
  status: number
  remark?: string
  activationToken?: string
  activationExpired?: string
  activationDate?: string
  deptId?: number
  positionId?: number
  realName?: string
  isDeptLeader?: number
}

// 创建账户DTO - 与后端Record完全对应
export interface SysAccountCreateDto {
  loginName: string
  password?: string
  accountType: number
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  dataScope?: number
  status: number
  remark?: string
  activationToken?: string
  activationExpired?: string
  activationDate?: string
  deptId?: number
  positionId?: number
  realName?: string
  isDeptLeader?: number
}

// 更新账户DTO - 与后端Record完全对应
export interface SysAccountUpdateDto {
  id: number
  loginName: string
  password?: string
  accountType: number
  nickname?: string
  mobile?: string
  email?: string
  avatar?: string
  dataScope?: number
  status: number
  remark?: string
  activationToken?: string
  activationExpired?: string
  activationDate?: string
  deptId?: number
  positionId?: number
  realName?: string
  isDeptLeader?: number
}

export const accountsApi = {
  // 分页查询账户列表
  getList: (params: SysAccountQueryDto) => 
    apiClient.get<PageResponse<SysAccountVO>>('/api/sysAccount/page', { params }),
  
  // 根据ID查询账户详情
  getById: (id: number) => 
    apiClient.get<SysAccountVO>(`/api/sysAccount/${id}`),
  
  // 创建账户
  create: (data: SysAccountCreateDto) => 
    apiClient.post<boolean>('/api/sysAccount', data),
  
  // 更新账户
  update: (data: SysAccountUpdateDto) => 
    apiClient.put<boolean>('/api/sysAccount', data),
  
  // 删除账户
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysAccount/${id}`),
  
  // 批量删除账户
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysAccount/batch', { data: { ids } }),
}