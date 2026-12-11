'use client'

import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 角色实体类型 - 与后端SysRole完全对应
 */
export interface SysRole extends BaseEntity {
  /** 角色ID */
  id: string
  /** 角色名称 */
  roleName: string
  /** 角色编码 */
  roleCode?: string
  /** 角色描述 */
  description?: string
  /** 数据权限范围 */
  dataScope?: number
  /** 状态 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 角色创建DTO
 */
export interface RoleCreateDto {
  /** 角色名称 */
  roleName: string
  /** 角色编码 */
  roleCode?: string
  /** 角色描述 */
  description?: string
  /** 数据权限范围 */
  dataScope?: number
  /** 状态 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 角色更新DTO
 */
export interface RoleUpdateDto extends RoleCreateDto {
  /** ID */
  id: string
  
  /** 版本号 */
  version?: number
}

/**
 * 角色查询DTO
 */
export interface RoleQueryDto extends BaseQuery {
  /** 角色名称 */
  roleName?: string
  /** 角色编码 */
  roleCode?: string
  /** 角色描述 */
  description?: string
  /** 数据权限范围 */
  dataScope?: number
  /** 状态 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 角色视图对象
 */
export type RoleVO = SysRole

import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'

export const roleApi = {
  // 分页查询角色列表
  getList: (params: RoleQueryDto) => 
    apiClient.get<Page<SysRole>>('/api/system/sys-role/page', { params }),

  // 根据ID查询角色详情
  getById: (id: string) =>
    apiClient.get<SysRole>(`/api/system/sys-role/${id}`),

  // 创建角色
  create: (data: RoleCreateDto) =>
    apiClient.post<SysRole>('/api/system/sys-role', data),

  // 更新角色
  update: (data: RoleUpdateDto) =>
    apiClient.put<SysRole>('/api/system/sys-role', data),

  // 删除角色
  delete: (id: string) =>
    apiClient.delete<boolean>(`/api/system/sys-role/${id}`),

  // 批量删除角色
  batchDelete: (ids: string[]) =>
    apiClient.delete<boolean>('/api/system/sys-role/batch', { data: ids }),

  // 导出角色数据
  export: (params: RoleQueryDto) =>
    apiClient.get('/api/system/sys-role/export', {
      params,
      responseType: 'blob'
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/system/sys-role/template', {
      responseType: 'blob'
    }),

  // 导入角色数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-role/import',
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

export function useRoleTableData(queryParams: RoleQueryDto, forceRefreshTrigger?: number) {
  return useTableData('role', roleApi.getList, queryParams, forceRefreshTrigger)
}

export function useCreateRole() {
  return useCreateMutation<RoleCreateDto>('role', '角色', roleApi.create)
}

export function useUpdateRole() {
  return useUpdateMutation<RoleUpdateDto>('role', '角色', roleApi.update)
}

export function useDeleteRole() {
  return useDeleteMutation('role', '角色', roleApi.delete)
}

export function useBatchDeleteRoles() {
  return useBatchDeleteMutation('role', '角色', roleApi.batchDelete)
}

export function useImportRoles() {
  return useImportMutation('role', roleApi.import)
}
