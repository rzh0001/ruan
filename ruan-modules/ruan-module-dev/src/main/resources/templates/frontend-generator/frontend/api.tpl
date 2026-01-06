import { apiClient } from '@/modules/commons/lib/api/client'
import type { Page } from '@/modules/commons/types/api'
import type {
  #(className),
  #(className)CreateDto,
  #(className)UpdateDto,
  #(className)QueryDto,
} from './#(entityName).types'

/**
 * #(tableComment) API服务
 */
export const #(entityName)Api = {
  /**
   * 分页查询#(tableComment)列表
   */
  getList: (params: #(className)QueryDto) => 
    apiClient.get<Page<#(className)>>('/api/#(moduleName)/#(entityName)/page', { params }),
  
#if(isTreeStructure)
  /**
   * 获取#(tableComment)树形数据
   */
  getTree: () => 
    apiClient.get<#(className)[]>('/api/#(moduleName)/#(entityName)/tree'),
  
#end
  /**
   * 根据ID查询#(tableComment)详情
   */
  getById: (id: number) => 
    apiClient.get<#(className)>(`/api/#(moduleName)/#(entityName)/${id}`),
  
  /**
   * 创建#(tableComment)
   */
  create: (data: #(className)CreateDto) => 
    apiClient.post<#(className)>('/api/#(moduleName)/#(entityName)', data),
  
  /**
   * 更新#(tableComment)
   */
  update: (data: #(className)UpdateDto) => 
    apiClient.put<#(className)>('/api/#(moduleName)/#(entityName)', data),
  
  /**
   * 删除#(tableComment)
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/#(moduleName)/#(entityName)/${id}`),
  
  /**
   * 批量删除#(tableComment)
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/#(moduleName)/#(entityName)/batch', { data: ids }),

  /**
   * 导出#(tableComment)数据
   */
  export: (params: #(className)QueryDto) =>
    apiClient.get('/api/#(moduleName)/#(entityName)/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入#(tableComment)数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/#(moduleName)/#(entityName)/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}