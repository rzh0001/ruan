import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import type {
  SysDept,
  SysDeptCreateDto,
  SysDeptUpdateDto,
  SysDeptQueryDto,
} from './sysDept.types'

/**
 * 部门表 API服务
 */
export const sysDeptApi = {
  /**
   * 分页查询部门表列表
   */
  getList: (params: SysDeptQueryDto) => 
    apiClient.get<Page<SysDept>>('/api/system/sys-dept/page', { params }),
  
  /**
   * 获取部门表树形数据
   */
  getTree: () => 
    apiClient.get<SysDept[]>('/api/system/sys-dept/tree'),
  
  /**
   * 根据ID查询部门表详情
   */
  getById: (id: number) => 
    apiClient.get<SysDept>(`/api/system/sys-dept/${id}`),
  
  /**
   * 创建部门表
   */
  create: (data: SysDeptCreateDto) => 
    apiClient.post<SysDept>('/api/system/sys-dept', data),
  
  /**
   * 更新部门表
   */
  update: (data: SysDeptUpdateDto) => 
    apiClient.put<SysDept>('/api/system/sys-dept', data),
  
  /**
   * 删除部门表
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/system/sys-dept/${id}`),
  
  /**
   * 批量删除部门表
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/system/sys-dept/batch', { data: ids }),

  /**
   * 导出部门表数据
   */
  export: (params: SysDeptQueryDto) =>
    apiClient.get('/api/system/sys-dept/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入部门表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-dept/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}