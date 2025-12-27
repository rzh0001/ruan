import { apiClient } from '@/modules/commons/lib/api/client'
import type { DevColumnConfig, ColumnConfigQueryDto, ColumnConfigCreateDto, ColumnConfigUpdateDto} from './columnConfig.types'
import type { Page } from '@/modules/commons/types/api'

export const columnConfigApi = {
  // 分页查询开发工具字段配置列表
  getList: (params: ColumnConfigQueryDto) => 
    apiClient.get<Page<DevColumnConfig>>('/api/devColumnConfig/page', { params }),
  
  // 根据ID查询开发工具字段配置详情
  getById: (id: number) => 
    apiClient.get<DevColumnConfig>(`/api/devColumnConfig/${id}`),
  
  // 创建开发工具字段配置
  create: (data: ColumnConfigCreateDto) => 
    apiClient.post<DevColumnConfig>('/api/devColumnConfig', data),
  
  // 更新开发工具字段配置
  update: (data: ColumnConfigUpdateDto) => 
    apiClient.put<DevColumnConfig>('/api/devColumnConfig', data),
  
  // 删除开发工具字段配置
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/devColumnConfig/${id}`),
  
  // 批量删除开发工具字段配置
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/devColumnConfig/batch', { data: ids }),

  // 导出开发工具字段配置数据
  export: (params: ColumnConfigQueryDto) =>
    apiClient.get('/api/devColumnConfig/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/devColumnConfig/template', { 
      responseType: 'blob' 
    }),

  // 导入开发工具字段配置数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/devColumnConfig/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}