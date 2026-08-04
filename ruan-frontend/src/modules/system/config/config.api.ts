import { apiClient } from '@/lib/client'
import type { SysConfig, ConfigQueryDto, ConfigCreateDto, ConfigUpdateDto} from './config.types'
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