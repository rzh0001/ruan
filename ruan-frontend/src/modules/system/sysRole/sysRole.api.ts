import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysRole, SysRoleQueryDto, SysRoleCreateDto, SysRoleUpdateDto } from './sysRole.types'
import type { Page } from '@/modules/commons/types/api'

export const sysRoleApi = {
  // 分页查询角色列表
  getList: (params: SysRoleQueryDto) => 
    apiClient.get<Page<SysRole>>('/api/sysRole/page', { params }),
  
  // 根据ID查询角色详情
  getById: (id: number) => 
    apiClient.get<SysRole>(`/api/sysRole/${id}`),
  
  // 创建角色
  create: (data: SysRoleCreateDto) => 
    apiClient.post<SysRole>('/api/sysRole', data),
  
  // 更新角色
  update: (data: SysRoleUpdateDto) => 
    apiClient.put<SysRole>('/api/sysRole', data),
  
  // 删除角色
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysRole/${id}`),
  
  // 批量删除角色
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysRole/batch', { data: ids }),

  // 导出角色数据
  export: (params: SysRoleQueryDto) =>
    apiClient.get('/api/sysRole/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/sysRole/template', { 
      responseType: 'blob' 
    }),

  // 导入角色数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/sysRole/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}