import { apiClient } from '@/modules/commons/lib/api/client'
import type { #(entityClassName), #(frontendComponentName)QueryDto, #(frontendComponentName)CreateDto, #(frontendComponentName)UpdateDto#if(isTreeMode), #(entityClassName)TreeVO#end } from './#(frontendEntityName).types'
import type { Page } from '@/modules/commons/types/api'

export const #(frontendEntityName)Api = {
  // 分页查询#(tableComment)列表
  getList: (params: #(frontendComponentName)QueryDto) => 
    apiClient.get<Page<#(entityClassName)>>('#(apiBasePath)/#(entityName)/page', { params }),
  
  // 根据ID查询#(tableComment)详情
  getById: (id: number) => 
    apiClient.get<#(entityClassName)>(`#(apiBasePath)/#(entityName)/${id}`),
  
  // 创建#(tableComment)
  create: (data: #(frontendComponentName)CreateDto) => 
    apiClient.post<#(entityClassName)>('#(apiBasePath)/#(entityName)', data),
  
  // 更新#(tableComment)
  update: (data: #(frontendComponentName)UpdateDto) => 
    apiClient.put<#(entityClassName)>('#(apiBasePath)/#(entityName)', data),
  
  // 删除#(tableComment)
  delete: (id: number) => 
    apiClient.delete<boolean>(`#(apiBasePath)/#(entityName)/${id}`),
  
  // 批量删除#(tableComment)
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('#(apiBasePath)/#(entityName)/batch', { data: ids }),

#if(isTreeMode)
  // 获取#(tableComment)树形结构
  getTree: () => 
    apiClient.get<#(entityClassName)TreeVO[]>('#(apiBasePath)/#(entityName)/tree'),

#end
  // 导出#(tableComment)数据
  export: (params: #(frontendComponentName)QueryDto) =>
    apiClient.get('#(apiBasePath)/#(entityName)/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('#(apiBasePath)/#(entityName)/template', { 
      responseType: 'blob' 
    }),

  // 导入#(tableComment)数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '#(apiBasePath)/#(entityName)/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}