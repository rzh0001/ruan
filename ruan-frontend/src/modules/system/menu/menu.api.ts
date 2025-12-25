import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysMenu, MenuQueryDto, MenuCreateDto, MenuUpdateDto, SysMenuTreeVO } from './menu.types'
import type { Page } from '@/modules/commons/types/api'

export const menuApi = {
  // 分页查询菜单列表
  getList: (params: MenuQueryDto) => 
    apiClient.get<Page<SysMenu>>('/api/sysMenu/page', { params }),
  
  // 根据ID查询菜单详情
  getById: (id: number) => 
    apiClient.get<SysMenu>(`/api/sysMenu/${id}`),
  
  // 创建菜单
  create: (data: MenuCreateDto) => 
    apiClient.post<SysMenu>('/api/sysMenu', data),
  
  // 更新菜单
  update: (data: MenuUpdateDto) => 
    apiClient.put<SysMenu>('/api/sysMenu', data),
  
  // 删除菜单
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysMenu/${id}`),
  
  // 批量删除菜单
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysMenu/batch', { data: ids }),

  // 获取菜单树形结构
  getTree: () => 
    apiClient.get<SysMenuTreeVO[]>('/api/sysMenu/tree'),

  // 导出菜单数据
  export: (params: MenuQueryDto) =>
    apiClient.get('/api/sysMenu/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/sysMenu/template', { 
      responseType: 'blob' 
    }),

  // 导入菜单数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/sysMenu/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}