import { apiClient } from '@/modules/commons/lib/api/client'
import type { #(entityClassName), #(entityClassName)QueryDto, #(entityClassName)CreateDto, #(entityClassName)UpdateDto } from './#(entityName).types'
import type { Page } from '@/modules/commons/types/api'

export const #(entityName)Api = {
  // 分页查询#(tableComment)列表
  getList: (params: #(entityClassName)QueryDto) => 
    apiClient.get<Page<#(entityClassName)>>('#(apiBasePath)/sys#(entityClassName)/page', { params }),
  
  // 根据ID查询#(tableComment)详情
  getById: (id: number) => 
    apiClient.get<#(entityClassName)>(`#(apiBasePath)/sys#(entityClassName)/${id}`),
  
  // 创建#(tableComment)
  create: (data: #(entityClassName)CreateDto) => 
    apiClient.post<#(entityClassName)>('#(apiBasePath)/sys#(entityClassName)', data),
  
  // 更新#(tableComment)
  update: (data: #(entityClassName)UpdateDto) => 
    apiClient.put<#(entityClassName)>('#(apiBasePath)/sys#(entityClassName)', data),
  
  // 删除#(tableComment)
  delete: (id: number) => 
    apiClient.delete<boolean>(`#(apiBasePath)/sys#(entityClassName)/${id}`),
  
  // 批量删除#(tableComment)
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('#(apiBasePath)/sys#(entityClassName)/batch', { data: ids }),

  // 导出#(tableComment)数据
  export: (params: #(entityClassName)QueryDto) =>
    apiClient.get('#(apiBasePath)/sys#(entityClassName)/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('#(apiBasePath)/sys#(entityClassName)/template', { 
      responseType: 'blob' 
    }),

  // 导入#(tableComment)数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '#(apiBasePath)/sys#(entityClassName)/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}