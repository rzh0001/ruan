import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysAccountQueryDto } from '../types/account'

// API响应类型
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
}

// 分页响应类型 - 与MyBatis-Flex Page对象字段对应
export interface PageResponse<T> {
  records: T[]
  totalRow: number      // MyBatis-Flex使用totalRow
  pageNumber: number    // MyBatis-Flex使用pageNumber
  pageSize: number      // MyBatis-Flex使用pageSize
  totalPage: number     // MyBatis-Flex使用totalPage
}

// 账户实体类型 - 与后端SysAccount实体完全对应
export interface SysAccount {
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
  // BaseEntity字段
  created?: string
  createdBy?: number
  updated?: string
  updatedBy?: number
  version: number  // 乐观锁版本号，必填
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
  version: number  // 乐观锁版本号，必填
}

export const accountsApi = {
  // 分页查询账户列表
  getList: (params: SysAccountQueryDto) => 
    apiClient.get<PageResponse<SysAccount>>('/sysAccount/page', { params }),
  
  // 根据ID查询账户详情
  getById: (id: number) => 
    apiClient.get<SysAccount>(`/sysAccount/${id}`),
  
  // 创建账户
  create: (data: SysAccountCreateDto) => 
    apiClient.post<boolean>('/sysAccount', data),
  
  // 更新账户
  update: (data: SysAccountUpdateDto) => 
    apiClient.put<boolean>('/sysAccount', data),
  
  // 删除账户
  delete: (id: number) => 
    apiClient.delete<boolean>(`/sysAccount/${id}`),
  
  // 批量删除账户
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/sysAccount/batch', { data: ids }),
}