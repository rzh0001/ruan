'use client'

import type { Page } from '@/types/api'
import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 字典表 视图对象（对应后端 Dict VO）
 */
export interface SysDict extends BaseEntity {
  /** 字典名称 */
  dictName: string
  /** 字典标识 */
  dictCode: string
  /** 字典描述 */
  description?: string
}

/**
 * 字典表 创建DTO
 */
export interface SysDictCreateDto {
  /** 字典名称 */
  dictName: string
  /** 字典标识 */
  dictCode: string
  /** 字典描述 */
  description?: string
}

/**
 * 字典表 更新DTO
 */
export interface SysDictUpdateDto extends SysDictCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 字典表 查询DTO
 */
export interface SysDictQueryDto extends BaseQuery {
  /** 字典名称 */
  dictName?: string
  /** 字典标识 */
  dictCode?: string
}

import { apiClient } from '@/lib/client'

/**
 * 字典表 API服务
 */
export const sysDictApi = {
  /**
   * 分页查询字典表列表
   */
  getList: (params: SysDictQueryDto) => 
    apiClient.get<Page<SysDict>>('/api/system/sys-dict/page', { params }),
  
  /**
   * 根据ID查询字典表详情
   */
  getById: (id: string) => 
    apiClient.get<SysDict>(`/api/system/sys-dict/${id}`),
  
  /**
   * 创建字典表
   */
  create: (data: SysDictCreateDto) => 
    apiClient.post<SysDict>('/api/system/sys-dict', data),
  
  /**
   * 更新字典表
   */
  update: (data: SysDictUpdateDto) => 
    apiClient.put<SysDict>('/api/system/sys-dict', data),
  
  /**
   * 删除字典表
   */
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-dict/${id}`),
  
  /**
   * 批量删除字典表
   */
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-dict/batch', { data: ids }),

  /**
   * 导出字典表数据
   */
  export: (params: SysDictQueryDto) =>
    apiClient.get('/api/system/sys-dict/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入字典表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-dict/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}

import { useQuery } from '@tanstack/react-query'
import { useTableData } from '@/hooks/useTableData'
import { defaultQueryConfig } from '@/utils/query-utils'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysDictTableData(queryParams: SysDictQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDict', sysDictApi.getList, queryParams, forceRefreshTrigger)
}

/** 获取单个字典表详情 */
export function useGetSysDict(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDict', id],
    queryFn: () => sysDictApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysDict() {
  return useCreateMutation<SysDictCreateDto>('sysDict', '字典表', sysDictApi.create)
}

export function useUpdateSysDict() {
  return useUpdateMutation<SysDictUpdateDto>('sysDict', '字典表', sysDictApi.update)
}

export function useDeleteSysDict() {
  return useDeleteMutation('sysDict', '字典表', sysDictApi.delete)
}

export function useBatchDeleteSysDicts() {
  return useBatchDeleteMutation('sysDict', '字典表', sysDictApi.batchDelete)
}

export function useImportSysDicts() {
  return useImportMutation('sysDict', sysDictApi.import)
}
