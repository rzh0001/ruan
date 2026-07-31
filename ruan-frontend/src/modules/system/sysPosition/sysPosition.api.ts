import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import type {
  SysPosition,
  SysPositionCreateDto,
  SysPositionUpdateDto,
  SysPositionQueryDto,
} from './sysPosition.types'

/**
 * 职位表 API服务
 */
export const sysPositionApi = {
  /**
   * 分页查询职位表列表
   */
  getList: (params: SysPositionQueryDto) => 
    apiClient.get<Page<SysPosition>>('/api/system/sys-position/page', { params }),
  
  /**
   * 根据ID查询职位表详情
   */
  getById: (id: number) => 
    apiClient.get<SysPosition>(`/api/system/sys-position/${id}`),
  
  /**
   * 创建职位表
   */
  create: (data: SysPositionCreateDto) => 
    apiClient.post<SysPosition>('/api/system/sys-position', data),
  
  /**
   * 更新职位表
   */
  update: (data: SysPositionUpdateDto) => 
    apiClient.put<SysPosition>('/api/system/sys-position', data),
  
  /**
   * 删除职位表
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/system/sys-position/${id}`),
  
  /**
   * 批量删除职位表
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/system/sys-position/batch', { data: ids }),

  /**
   * 导出职位表数据
   */
  export: (params: SysPositionQueryDto) =>
    apiClient.get('/api/system/sys-position/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入职位表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-position/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}