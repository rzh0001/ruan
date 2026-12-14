'use client'

import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 账户视图对象（对应后端 SysAccount VO）
 */
export interface SysAccount extends BaseEntity {
  /** 主键 */
  id: string
  /** 登录账号 */
  loginName: string
  /** 账户类型 */
  accountType: number
  /** 昵称 */
  nickname?: string
  /** 手机电话 */
  mobile?: string
  /** 邮件 */
  email?: string
  /** 账户头像 */
  avatar?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 数据状态 */
  status: number
  /** 备注 */
  remark?: string
  /** 过期时间 */
  activationExpired?: string
  /** 激活时间 */
  activationDate?: string
  /** 所属部门ID（编辑表单需要；详情展示用 deptName） */
  deptId?: string
  /** 所属部门名称（对应后端 VO） */
  deptName?: string
  /** 职位ID（编辑表单需要；详情展示用 positionName） */
  positionId?: string
  /** 职位名称（对应后端 VO） */
  positionName?: string
  /** 真实姓名 */
  realName?: string
  /** 是否部门主管 */
  isDeptLeader?: number
}

/**
 * 账户创建DTO
 */
export interface AccountCreateDto {
  /** 登录账号 */
  loginName: string
  /** 密码 */
  password?: string
  /** 账户类型 */
  accountType: number
  /** 昵称 */
  nickname?: string
  /** 手机电话 */
  mobile?: string
  /** 邮件 */
  email?: string
  /** 账户头像 */
  avatar?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 数据状态 */
  status: number
  /** 备注 */
  remark?: string
  /** 过期时间 */
  activationExpired?: string
  /** 激活时间 */
  activationDate?: string
  /** 所属部门ID */
  deptId?: string
  /** 职位ID */
  positionId?: string
  /** 真实姓名 */
  realName?: string
  /** 是否部门主管 */
  isDeptLeader?: number
}

/**
 * 账户更新DTO
 */
export interface AccountUpdateDto extends AccountCreateDto {
  /** ID */
  id: string
  
  /** 版本号 */
  version?: number
}

/**
 * 账户查询DTO
 */
export interface AccountQueryDto extends BaseQuery {
  /** 登录账号 */
  loginName?: string
  /** 账户类型 */
  accountType?: number
  /** 昵称 */
  nickname?: string
  /** 手机电话 */
  mobile?: string
  /** 邮件 */
  email?: string
  /** 账户头像 */
  avatar?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 数据状态 */
  status?: number
  /** 备注 */
  remark?: string
  /** 过期时间 */
  activationExpired?: string
  /** 激活时间 */
  activationDate?: string
  /** 所属部门ID */
  deptId?: string
  /** 职位ID */
  positionId?: string
  /** 真实姓名 */
  realName?: string
  /** 是否部门主管 */
  isDeptLeader?: number
}

/**
 * 账户视图对象
 */
export type AccountVO = SysAccount

import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'

export const accountApi = {
  // 分页查询账户列表
  getList: (params: AccountQueryDto) => 
    apiClient.get<Page<SysAccount>>('/api/system/sys-account/page', { params }),
  
  // 根据ID查询账户详情
  getById: (id: string) => 
    apiClient.get<SysAccount>(`/api/system/sys-account/${id}`),
  
  // 创建账户
  create: (data: AccountCreateDto) => 
    apiClient.post<SysAccount>('/api/system/sys-account', data),
  
  // 更新账户
  update: (data: AccountUpdateDto) => 
    apiClient.put<SysAccount>('/api/system/sys-account', data),
  
  // 删除账户
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-account/${id}`),
  
  // 批量删除账户
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-account/batch', { data: ids }),

  // 导出账户数据
  export: (params: AccountQueryDto) =>
    apiClient.get('/api/system/sys-account/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/system/sys-account/template', { 
      responseType: 'blob' 
    }),

  // 导入账户数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-account/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}

import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

const EXTRA_KEYS = [['deptTree']]

export function useAccountTableData(queryParams: AccountQueryDto, forceRefreshTrigger?: number) {
  return useTableData('account', accountApi.getList, queryParams, forceRefreshTrigger)
}

export function useCreateAccount() {
  return useCreateMutation<AccountCreateDto>('account', '账户', accountApi.create, EXTRA_KEYS)
}

export function useUpdateAccount() {
  return useUpdateMutation<AccountUpdateDto>('account', '账户', accountApi.update, EXTRA_KEYS)
}

export function useDeleteAccount() {
  return useDeleteMutation('account', '账户', accountApi.delete, EXTRA_KEYS)
}

export function useBatchDeleteAccounts() {
  return useBatchDeleteMutation('account', '账户', accountApi.batchDelete, EXTRA_KEYS)
}

export function useImportAccounts() {
  return useImportMutation('account', accountApi.import, EXTRA_KEYS)
}
