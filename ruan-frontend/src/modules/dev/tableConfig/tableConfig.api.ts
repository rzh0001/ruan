import { apiClient } from '@/lib/client'
import type { 
  DevTableConfig, 
  TableConfigQueryDto, 
  TableConfigCreateDto, 
  TableConfigUpdateDto, 
  CodeGenerationOptions,
  DevColumnConfig,
  ColumnConfigQueryDto,
  ColumnConfigCreateDto,
  ColumnConfigUpdateDto,
  ColumnInfo
} from './tableConfig.types'
import type { Page } from '@/types/api'

export const tableConfigApi = {
  // 分页查询开发工具表配置列表
  getList: (params: TableConfigQueryDto) => 
    apiClient.get<Page<DevTableConfig>>('/api/dev/table-config/page', { params }),
  
  // 根据ID查询开发工具表配置详情
  getById: (id: number) => 
    apiClient.get<DevTableConfig>(`/api/dev/table-config/${id}`),
  
  // 创建开发工具表配置
  create: (data: TableConfigCreateDto) => 
    apiClient.post<DevTableConfig>('/api/dev/table-config', data),
  
  // 更新开发工具表配置
  update: (data: TableConfigUpdateDto) => 
    apiClient.put<DevTableConfig>('/api/dev/table-config', data),
  
  // 删除开发工具表配置
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/dev/table-config/${id}`),
  
  // 批量删除开发工具表配置
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/dev/table-config/batch', { data: ids }),

  // 导出开发工具表配置数据
  export: (params: TableConfigQueryDto) =>
    apiClient.get('/api/dev/table-config/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/dev/table-config/template', { 
      responseType: 'blob' 
    }),

  // 导入开发工具表配置数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/dev/table-config/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },

  // 获取可用的数据库表列表
  getAvailableTables: () =>
    apiClient.get<any[]>('/api/database/metadata/tables'),

  // 获取指定表的字段信息
  getTableColumns: (tableName: string) =>
    apiClient.get<ColumnInfo[]>(`/api/database/metadata/tables/${encodeURIComponent(tableName)}/columns`),

  // 根据表名生成默认配置
  generateDefaultConfig: (tableName: string) =>
    apiClient.post<DevTableConfig>(`/api/dev/table-config/generate-default/${encodeURIComponent(tableName)}`),

  // TODO: 后续添加代码生成选项相关的API
  // // 获取表配置的代码生成选项
  // getGenerationOptions: (tableId: number) =>
  //   apiClient.get<CodeGenerationOptions>(`/api/dev/table-config/${tableId}/generation-options`),

  // // 更新表配置的代码生成选项
  // updateGenerationOptions: (tableId: number, options: CodeGenerationOptions) =>
  //   apiClient.put<CodeGenerationOptions>(`/api/dev/table-config/${tableId}/generation-options`, options),
}

/**
 * 字段配置相关API
 */
export const columnConfigApi = {
  // 查询开发工具字段配置列表（全部数据，不分页）
  getList: (params: ColumnConfigQueryDto) => 
    apiClient.get<DevColumnConfig[]>('/api/dev/column-config/list', { params }),
  
  // 分页查询开发工具字段配置列表
  getPage: (params: ColumnConfigQueryDto) => 
    apiClient.get<Page<DevColumnConfig>>('/api/dev/column-config/page', { params }),
  
  // 根据ID查询开发工具字段配置详情
  getById: (id: number) => 
    apiClient.get<DevColumnConfig>(`/api/dev/column-config/${id}`),
  
  // 创建开发工具字段配置
  create: (data: ColumnConfigCreateDto) => 
    apiClient.post<DevColumnConfig>('/api/dev/column-config', data),
  
  // 更新开发工具字段配置
  update: (data: ColumnConfigUpdateDto) => 
    apiClient.put<DevColumnConfig>('/api/dev/column-config', data),
  
  // 删除开发工具字段配置
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/dev/column-config/${id}`),
  
  // 批量删除开发工具字段配置
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/dev/column-config/batch', { data: ids }),

  // 导出开发工具字段配置数据
  export: (params: ColumnConfigQueryDto) =>
    apiClient.get('/api/dev/column-config/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/dev/column-config/template', { 
      responseType: 'blob' 
    }),

  // 导入开发工具字段配置数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/dev/column-config/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}