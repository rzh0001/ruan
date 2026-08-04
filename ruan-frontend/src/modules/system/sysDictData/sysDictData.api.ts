import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import type {
  SysDictData,
  SysDictDataTreeVO,
  SysDictDataCreateDto,
  SysDictDataUpdateDto,
  SysDictDataQueryDto,
  SysDictDataSimple,
} from './sysDictData.types'

/**
 * 字典数据表 API服务
 */
export const sysDictDataApi = {
  /**
   * 分页查询字典数据表列表
   */
  getList: (params: SysDictDataQueryDto) => 
    apiClient.get<Page<SysDictData>>('/api/system/sys-dict-data/page', { params }),
  
  /**
   * 获取字典数据表树形数据
   */
  getTree: () => 
    apiClient.get<SysDictDataTreeVO[]>('/api/system/sys-dict-data/tree'),
  
  /**
   * 根据ID查询字典数据表详情
   */
  getById: (id: string) => 
    apiClient.get<SysDictData>(`/api/system/sys-dict-data/${id}`),
  
  /**
   * 创建字典数据表
   */
  create: (data: SysDictDataCreateDto) => 
    apiClient.post<SysDictData>('/api/system/sys-dict-data', data),
  
  /**
   * 更新字典数据表
   */
  update: (data: SysDictDataUpdateDto) => 
    apiClient.put<SysDictData>('/api/system/sys-dict-data', data),
  
  /**
   * 删除字典数据表
   */
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-dict-data/${id}`),
  
  /**
   * 批量删除字典数据表
   */
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-dict-data/batch', { data: ids }),

  /**
   * 导出字典数据表数据
   */
  export: (params: SysDictDataQueryDto) =>
    apiClient.get('/api/system/sys-dict-data/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入字典数据表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-dict-data/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },

  /**
   * 获取所有字典数据（按字典编码归类，精简版）
   * 用于前端字典选择组件
   */
  getAllDictData: () =>
    apiClient.get<Record<string, SysDictDataSimple[]>>('/api/system/sys-dict-data/all/grouped/simple'),

  /**
   * 根据字典编码获取字典数据列表
   */
  getListByDictCode: (dictCode: string) =>
    apiClient.get<SysDictData[]>(`/api/system/sys-dict-data/list/${dictCode}`),
}