'use client'

import { useQuery } from '@tanstack/react-query'
import type { Page, BaseQuery } from '@/types/api'
import { apiClient } from '@/lib/client'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
} from '@/hooks/useCrudMutations'
import type { SysApp } from '@/app-registry/apps'

export type { SysApp }

/** 应用创建参数 */
export interface SysAppCreateDto {
  appCode: string
  appName: string
  icon?: string
  basePath: string
  defaultPath: string
  sortOrder?: number
  status?: number
}

/** 应用更新参数 */
export interface SysAppUpdateDto extends SysAppCreateDto {
  id: string
  version?: number
}

/** 应用查询参数 */
export interface SysAppQueryDto extends BaseQuery {
  appCode?: string
  appName?: string
  status?: number
}

/** 应用元数据 API（不含任何权限/布局字段） */
export const sysAppApi = {
  getList: (params: SysAppQueryDto) =>
    apiClient.get<Page<SysApp>>('/api/system/apps/page', { params }),
  getById: (id: string) => apiClient.get<SysApp>(`/api/system/apps/${id}`),
  create: (data: SysAppCreateDto) => apiClient.post<SysApp>('/api/system/apps', data),
  update: (data: SysAppUpdateDto) => apiClient.put<SysApp>('/api/system/apps', data),
  delete: (id: string) => apiClient.delete<boolean>(`/api/system/apps/${id}`),
  batchDelete: (ids: string[]) =>
    apiClient.delete<boolean>('/api/system/apps/batch', { data: ids }),
  export: (params: SysAppQueryDto) =>
    apiClient.get('/api/system/apps/export', { params, responseType: 'blob' }),
}

export function useSysAppTableData(queryParams: SysAppQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysApp', sysAppApi.getList, queryParams, forceRefreshTrigger)
}

export function useGetSysApp(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysApp', id],
    queryFn: () => sysAppApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysApp() {
  return useCreateMutation<SysAppCreateDto>('sysApp', '应用', sysAppApi.create, [['apps']])
}

export function useUpdateSysApp() {
  return useUpdateMutation<SysAppUpdateDto>('sysApp', '应用', sysAppApi.update, [['apps']])
}

export function useDeleteSysApp() {
  return useDeleteMutation('sysApp', '应用', sysAppApi.delete, [['apps']])
}

export function useBatchDeleteSysApps() {
  return useBatchDeleteMutation('sysApp', '应用', sysAppApi.batchDelete, [['apps']])
}
