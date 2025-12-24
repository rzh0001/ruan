import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysDept, SysDeptQueryDto, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'
import type { Page } from '@/modules/commons/types/api'

// 部门树形结构类型
export interface SysDeptTreeVO extends SysDept {
  children?: SysDeptTreeVO[]
}

export const sysDeptApi = {
  // 分页查询部门列表
  getList: (params: SysDeptQueryDto) => 
    apiClient.get<Page<SysDept>>('/api/sysDept/page', { params }),
  
  // 根据ID查询部门详情
  getById: (id: number) => 
    apiClient.get<SysDept>(`/api/sysDept/${id}`),
  
  // 创建部门
  create: (data: SysDeptCreateDto) => 
    apiClient.post<SysDept>('/api/sysDept', data),
  
  // 更新部门
  update: (data: SysDeptUpdateDto) => 
    apiClient.put<SysDept>('/api/sysDept', data),
  
  // 删除部门
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysDept/${id}`),
  
  // 批量删除部门
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysDept/batch', { data: ids }),

  // 获取部门树形结构
  getTree: () =>
    apiClient.get<SysDeptTreeVO[]>('/api/sysDept/tree'),

  // 获取子部门ID列表
  getChildDeptIds: (deptId: number) =>
    apiClient.get<number[]>(`/api/sysDept/${deptId}/children`),

  // 导出部门数据
  export: (params: SysDeptQueryDto) =>
    apiClient.get('/api/sysDept/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/sysDept/template', { 
      responseType: 'blob' 
    }),

  // 导入部门数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/sysDept/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}