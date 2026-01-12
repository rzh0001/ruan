import { apiClient } from '@/modules/commons/lib/api/client'
import type { DevColumnConfig, ColumnConfigQueryDto, ColumnConfigCreateDto, ColumnConfigUpdateDto} from './columnConfig.types'
import type { Page } from '@/modules/commons/types/api'

export const columnConfigApi = {
  // 查询开发工具字段配置列表（全部数据，不分页）
  getList: (params: ColumnConfigQueryDto) => 
    apiClient.get<DevColumnConfig[]>('/api/dev/column-config/list', { params }),
  
  // 分页查询开发工具字段配置列表
  getPage: (params: ColumnConfigQueryDto) => 
    apiClient.get<Page<DevColumnConfig>>('/api/dev/column-config/page', { params }),
  
  // 根据ID查询开发工具字段配置详情
  getById: (id: number) => 
    apiClient.get<DevColumnConfig>(`/api/dev/column-config/${id}`),
  
  // 创建开发工具字段配置
  create: (data: ColumnConfigCreateDto) => 
    apiClient.post<DevColumnConfig>('/api/dev/column-config', data),
  
  // 更新开发工具字段配置
  update: (data: ColumnConfigUpdateDto) => 
    apiClient.put<DevColumnConfig>('/api/dev/column-config', data),
  
  // 删除开发工具字段配置
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/dev/column-config/${id}`),
  
  // 批量删除开发工具字段配置
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/dev/column-config/batch', { data: ids }),

  // 导出开发工具字段配置数据
  export: (params: ColumnConfigQueryDto) =>
    apiClient.get('/api/dev/column-config/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/dev/column-config/template', { 
      responseType: 'blob' 
    }),

  // 导入开发工具字段配置数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/dev/column-config/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}