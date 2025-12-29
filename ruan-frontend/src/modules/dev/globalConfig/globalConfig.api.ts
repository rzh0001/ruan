import { apiClient } from '@/modules/commons/lib/api/client'
import type { DevGlobalConfig, GlobalConfigQueryDto, GlobalConfigCreateDto, GlobalConfigUpdateDto} from './globalConfig.types'
import type { Page } from '@/modules/commons/types/api'

export const globalConfigApi = {
  // 分页查询开发工具全局配置列表
  getList: (params: GlobalConfigQueryDto) => 
    apiClient.get<Page<DevGlobalConfig>>('/api/devGlobalConfig/page', { params }),
  
  // 根据ID查询开发工具全局配置详情
  getById: (id: number) => 
    apiClient.get<DevGlobalConfig>(`/api/devGlobalConfig/${id}`),
  
  // 创建开发工具全局配置
  create: (data: GlobalConfigCreateDto) => 
    apiClient.post<DevGlobalConfig>('/api/devGlobalConfig', data),
  
  // 更新开发工具全局配置
  update: (data: GlobalConfigUpdateDto) => 
    apiClient.put<DevGlobalConfig>('/api/devGlobalConfig', data),
  
  // 删除开发工具全局配置
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/devGlobalConfig/${id}`),
  
  // 批量删除开发工具全局配置
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/devGlobalConfig/batch', { data: ids }),

  // 导出开发工具全局配置数据
  export: (params: GlobalConfigQueryDto) =>
    apiClient.get('/api/devGlobalConfig/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/devGlobalConfig/template', { 
      responseType: 'blob' 
    }),

  // 导入开发工具全局配置数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/devGlobalConfig/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}