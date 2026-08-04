import { apiClient } from '@/lib/client'
import type { SysRole, RoleQueryDto, RoleCreateDto, RoleUpdateDto} from './role.types'
import type { Page } from '@/types/api'

export const roleApi = {
  // 分页查询角色列表
  getList: (params: RoleQueryDto) => 
    apiClient.get<Page<SysRole>>('/api/system/sys-role/page', { params }),

  // 根据ID查询角色详情
  getById: (id: string) =>
    apiClient.get<SysRole>(`/api/system/sys-role/${id}`),

  // 创建角色
  create: (data: RoleCreateDto) =>
    apiClient.post<SysRole>('/api/system/sys-role', data),

  // 更新角色
  update: (data: RoleUpdateDto) =>
    apiClient.put<SysRole>('/api/system/sys-role', data),

  // 删除角色
  delete: (id: string) =>
    apiClient.delete<boolean>(`/api/system/sys-role/${id}`),

  // 批量删除角色
  batchDelete: (ids: string[]) =>
    apiClient.delete<boolean>('/api/system/sys-role/batch', { data: ids }),

  // 导出角色数据
  export: (params: RoleQueryDto) =>
    apiClient.get('/api/system/sys-role/export', {
      params,
      responseType: 'blob'
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/system/sys-role/template', {
      responseType: 'blob'
    }),

  // 导入角色数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-role/import',
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}