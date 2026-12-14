'use client'

import type { Page } from '@/types/api'
import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 职位表 视图对象（对应后端 Position VO）
 */
export interface SysPosition extends BaseEntity {
  /** 职位名称 */
  positionName: string
  /** 职位编码 */
  positionCode?: string
  /** 职位级别，数字越大级别越高 */
  positionLevel?: number
  /** 所属部门ID（编辑表单需要；详情展示用 deptName） */
  deptId?: string
  /** 所属部门名称（对应后端 VO） */
  deptName?: string
  /** 数据权限类型 */
  dataScope?: number
  /** 职位描述 */
  description?: string
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 职位表 创建DTO
 */
export interface SysPositionCreateDto {
  /** 职位名称 */
  positionName: string
  /** 职位编码 */
  positionCode?: string
  /** 职位级别，数字越大级别越高 */
  positionLevel?: number
  /** 职位描述 */
  description?: string
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 职位表 更新DTO
 */
export interface SysPositionUpdateDto extends SysPositionCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 职位表 查询DTO
 */
export interface SysPositionQueryDto extends BaseQuery {
  /** 职位名称 */
  positionName?: string
  /** 职位编码 */
  positionCode?: string
  /** 状态：1正常，0停用 */
  status?: number
}

import { apiClient } from '@/lib/client'

/**
 * 职位表 API服务
 */
export const sysPositionApi = {
  /**
   * 分页查询职位表列表
   */
  getList: (params: SysPositionQueryDto) => 
    apiClient.get<Page<SysPosition>>('/api/system/sys-position/page', { params }),
  
  /**
   * 根据ID查询职位表详情
   */
  getById: (id: string) => 
    apiClient.get<SysPosition>(`/api/system/sys-position/${id}`),
  
  /**
   * 创建职位表
   */
  create: (data: SysPositionCreateDto) => 
    apiClient.post<SysPosition>('/api/system/sys-position', data),
  
  /**
   * 更新职位表
   */
  update: (data: SysPositionUpdateDto) => 
    apiClient.put<SysPosition>('/api/system/sys-position', data),
  
  /**
   * 删除职位表
   */
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-position/${id}`),
  
  /**
   * 批量删除职位表
   */
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-position/batch', { data: ids }),

  /**
   * 导出职位表数据
   */
  export: (params: SysPositionQueryDto) =>
    apiClient.get('/api/system/sys-position/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入职位表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-position/import', 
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

export function useSysPositionTableData(queryParams: SysPositionQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysPosition', sysPositionApi.getList, queryParams, forceRefreshTrigger)
}

/** 获取单个职位表详情 */
export function useGetSysPosition(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysPosition', id],
    queryFn: () => sysPositionApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysPosition() {
  return useCreateMutation<SysPositionCreateDto>('sysPosition', '职位表', sysPositionApi.create)
}

export function useUpdateSysPosition() {
  return useUpdateMutation<SysPositionUpdateDto>('sysPosition', '职位表', sysPositionApi.update)
}

export function useDeleteSysPosition() {
  return useDeleteMutation('sysPosition', '职位表', sysPositionApi.delete)
}

export function useBatchDeleteSysPositions() {
  return useBatchDeleteMutation('sysPosition', '职位表', sysPositionApi.batchDelete)
}

export function useImportSysPositions() {
  return useImportMutation('sysPosition', sysPositionApi.import)
}
