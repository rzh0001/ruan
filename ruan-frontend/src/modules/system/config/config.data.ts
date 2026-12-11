'use client'

import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 系统配置实体类型 - 与后端SysConfig完全对应
 */
export interface SysConfig extends BaseEntity {
  /** 主键ID */
  id: string
  /** 参数名称 */
  configName: string
  /** 参数键名 */
  configKey: string
  /** 参数键值 */
  configValue: string
  /** 备注 */
  remark?: string
}

/**
 * 系统配置创建DTO
 */
export interface ConfigCreateDto {
  /** 参数名称 */
  configName: string
  /** 参数键名 */
  configKey: string
  /** 参数键值 */
  configValue: string
  /** 备注 */
  remark?: string
}

/**
 * 系统配置更新DTO
 */
export interface ConfigUpdateDto extends ConfigCreateDto {
  /** ID */
  id: string

  /** 版本号 */
  version?: number
}

/**
 * 系统配置查询DTO
 */
export interface ConfigQueryDto extends BaseQuery {
  /** 参数名称 */
  configName?: string
  /** 参数键名 */
  configKey?: string
  /** 参数键值 */
  configValue?: string
  /** 备注 */
  remark?: string
}

/**
 * 系统配置视图对象
 */
export type ConfigVO = SysConfig

import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'

export const configApi = {
  // 分页查询系统配置列表
  getList: (params: ConfigQueryDto) => 
    apiClient.get<Page<SysConfig>>('/api/system/sys-config/page', { params }),

  // 根据ID查询系统配置详情
  getById: (id: string) =>
    apiClient.get<SysConfig>(`/api/system/sys-config/${id}`),

  // 创建系统配置
  create: (data: ConfigCreateDto) =>
    apiClient.post<SysConfig>('/api/system/sys-config', data),

  // 更新系统配置
  update: (data: ConfigUpdateDto) =>
    apiClient.put<SysConfig>('/api/system/sys-config', data),

  // 删除系统配置
  delete: (id: string) =>
    apiClient.delete<boolean>(`/api/system/sys-config/${id}`),

  // 批量删除系统配置
  batchDelete: (ids: string[]) =>
    apiClient.delete<boolean>('/api/system/sys-config/batch', { data: ids }),

  // 导出系统配置数据
  export: (params: ConfigQueryDto) =>
    apiClient.get('/api/system/sys-config/export', {
      params,
      responseType: 'blob'
    }),
}

import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
} from '@/hooks/useCrudMutations'

export function useConfigTableData(queryParams: ConfigQueryDto, forceRefreshTrigger?: number) {
  return useTableData('config', configApi.getList, queryParams, forceRefreshTrigger)
}

export function useCreateConfig() {
  return useCreateMutation<ConfigCreateDto>('config', '系统配置', configApi.create)
}

export function useUpdateConfig() {
  return useUpdateMutation<ConfigUpdateDto>('config', '系统配置', configApi.update)
}

export function useDeleteConfig() {
  return useDeleteMutation('config', '系统配置', configApi.delete)
}

export function useBatchDeleteConfigs() {
  return useBatchDeleteMutation('config', '系统配置', configApi.batchDelete)
}
