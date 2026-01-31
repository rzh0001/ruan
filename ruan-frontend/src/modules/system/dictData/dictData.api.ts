import { apiClient } from '@/lib/client'
import type { SysDictData, SysDictDataSimple, DictDataQueryDto, DictDataCreateDto, DictDataUpdateDto, SysDictDataTreeVO } from './dictData.types'
import type { Page } from '@/types/api'

export const dictDataApi = {
  // 分页查询字典数据列表
  getList: (params: DictDataQueryDto) => 
    apiClient.get<Page<SysDictData>>('/api/sysDictData/page', { params }),
  
  // 根据ID查询字典数据详情
  getById: (id: number) => 
    apiClient.get<SysDictData>(`/api/sysDictData/${id}`),
  
  // 创建字典数据
  create: (data: DictDataCreateDto) => 
    apiClient.post<SysDictData>('/api/sysDictData', data),
  
  // 更新字典数据
  update: (data: DictDataUpdateDto) => 
    apiClient.put<SysDictData>('/api/sysDictData', data),
  
  // 删除字典数据
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysDictData/${id}`),
  
  // 批量删除字典数据
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysDictData/batch', { data: ids }),

  // 获取字典数据树形结构
  getTree: () => 
    apiClient.get<SysDictDataTreeVO[]>('/api/sysDictData/tree'),

  // 根据字典类型获取字典数据树形结构
  getTreeByDictCode: (dictCode: string) => 
    apiClient.get<SysDictDataTreeVO[]>(`/api/sysDictData/tree/${encodeURIComponent(dictCode)}`),

  // 根据字典类型获取字典数据列表
  getListByDictCode: (dictCode: string) => 
    apiClient.get<SysDictData[]>(`/api/sysDictData/listByType/${encodeURIComponent(dictCode)}`),

  // 获取所有字典数据（按字典编码归类）
  getAllDictData: () => 
    apiClient.get<Record<string, SysDictDataSimple[]>>('/api/sysDictData/getAllGrouped'),

  // 导出字典数据数据
  export: (params: DictDataQueryDto) =>
    apiClient.get('/api/sysDictData/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/sysDictData/template', { 
      responseType: 'blob' 
    }),

  // 导入字典数据数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/sysDictData/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}