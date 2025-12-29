import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysConfig, ConfigQueryDto, ConfigCreateDto, ConfigUpdateDto} from './config.types'
import type { Page } from '@/modules/commons/types/api'

export const configApi = {
  // 分页查询系统配置列表
  getList: (params: ConfigQueryDto) => 
    apiClient.get<Page<SysConfig>>('/api/sysConfig/page', { params }),
  
  // 根据ID查询系统配置详情
  getById: (id: number) => 
    apiClient.get<SysConfig>(`/api/sysConfig/${id}`),
  
  // 创建系统配置
  create: (data: ConfigCreateDto) => 
    apiClient.post<SysConfig>('/api/sysConfig', data),
  
  // 更新系统配置
  update: (data: ConfigUpdateDto) => 
    apiClient.put<SysConfig>('/api/sysConfig', data),
  
  // 删除系统配置
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysConfig/${id}`),
  
  // 批量删除系统配置
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysConfig/batch', { data: ids }),

  // 导出系统配置数据
  export: (params: ConfigQueryDto) =>
    apiClient.get('/api/sysConfig/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/sysConfig/template', { 
      responseType: 'blob' 
    }),

  // 导入系统配置数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/sysConfig/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}