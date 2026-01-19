import { apiClient } from '@/modules/commons/lib/api/client'
import type { Page } from '@/modules/commons/types/api'
import type {
  SysMenu,
  SysMenuCreateDto,
  SysMenuUpdateDto,
  SysMenuQueryDto,
} from './sysMenu.types'

/**
 * 菜单表 API服务
 */
export const sysMenuApi = {
  /**
   * 分页查询菜单表列表
   */
  getList: (params: SysMenuQueryDto) => 
    apiClient.get<Page<SysMenu>>('/api/system/sysMenu/page', { params }),
  
  /**
   * 获取菜单表树形数据
   */
  getTree: () => 
    apiClient.get<SysMenu[]>('/api/system/sysMenu/tree'),
  
  /**
   * 获取导航菜单树形数据（前端导航用）
   */
  getNavigationTree: () => 
    apiClient.get<SysMenu[]>('/api/system/sysMenu/navigation'),
  
  /**
   * 根据ID查询菜单表详情
   */
  getById: (id: number) => 
    apiClient.get<SysMenu>(`/api/system/sysMenu/${id}`),
  
  /**
   * 创建菜单表
   */
  create: (data: SysMenuCreateDto) => 
    apiClient.post<SysMenu>('/api/system/sysMenu', data),
  
  /**
   * 更新菜单表
   */
  update: (data: SysMenuUpdateDto) => 
    apiClient.put<SysMenu>('/api/system/sysMenu', data),
  
  /**
   * 删除菜单表
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/system/sysMenu/${id}`),
  
  /**
   * 批量删除菜单表
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/system/sysMenu/batch', { data: ids }),

  /**
   * 导出菜单表数据
   */
  export: (params: SysMenuQueryDto) =>
    apiClient.get('/api/system/sysMenu/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入菜单表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sysMenu/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}