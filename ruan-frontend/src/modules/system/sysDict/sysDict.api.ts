import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import type {
  SysDict,
  SysDictCreateDto,
  SysDictUpdateDto,
  SysDictQueryDto,
} from './sysDict.types'

/**
 * 字典表 API服务
 */
export const sysDictApi = {
  /**
   * 分页查询字典表列表
   */
  getList: (params: SysDictQueryDto) => 
    apiClient.get<Page<SysDict>>('/api/system/sysDict/page', { params }),
  
  /**
   * 根据ID查询字典表详情
   */
  getById: (id: number) => 
    apiClient.get<SysDict>(`/api/system/sysDict/${id}`),
  
  /**
   * 创建字典表
   */
  create: (data: SysDictCreateDto) => 
    apiClient.post<SysDict>('/api/system/sysDict', data),
  
  /**
   * 更新字典表
   */
  update: (data: SysDictUpdateDto) => 
    apiClient.put<SysDict>('/api/system/sysDict', data),
  
  /**
   * 删除字典表
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/system/sysDict/${id}`),
  
  /**
   * 批量删除字典表
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/system/sysDict/batch', { data: ids }),

  /**
   * 导出字典表数据
   */
  export: (params: SysDictQueryDto) =>
    apiClient.get('/api/system/sysDict/export', { 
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
      '/api/system/sysDict/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}