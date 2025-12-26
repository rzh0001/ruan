import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysDict, DictQueryDto, DictCreateDto, DictUpdateDto, SysDictTreeVO } from './dict.types'
import type { Page } from '@/modules/commons/types/api'

export const dictApi = {
  // 分页查询字典列表
  getList: (params: DictQueryDto) => 
    apiClient.get<Page<SysDict>>('/api/sysDict/page', { params }),
  
  // 根据ID查询字典详情
  getById: (id: number) => 
    apiClient.get<SysDict>(`/api/sysDict/${id}`),
  
  // 创建字典
  create: (data: DictCreateDto) => 
    apiClient.post<SysDict>('/api/sysDict', data),
  
  // 更新字典
  update: (data: DictUpdateDto) => 
    apiClient.put<SysDict>('/api/sysDict', data),
  
  // 删除字典
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysDict/${id}`),
  
  // 批量删除字典
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysDict/batch', { data: ids }),

  // 获取字典树形结构
  getTree: () => 
    apiClient.get<SysDictTreeVO[]>('/api/sysDict/tree'),

  // 导出字典数据
  export: (params: DictQueryDto) =>
    apiClient.get('/api/sysDict/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/sysDict/template', { 
      responseType: 'blob' 
    }),

  // 导入字典数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/sysDict/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}