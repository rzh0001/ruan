import { apiClient } from '@/modules/commons/lib/api/client'
import type { 
  CodeGenConfig,
  CodeGenConfigCreateDto,
  CodeGenConfigUpdateDto,
  CodeGenConfigQueryDto,
  CodeGenConfigVO,
  CodeGenFieldConfig,
  CodeGenFieldConfigUpdateDto,
  TableConfigDetail,
  GenerationOptions,
  GenerationResult
} from '../types'
import type { Page } from '@/modules/commons/types/api'

/**
 * 代码生成器API服务
 */
export const generatorApi = {
  // ==================== 表配置相关 ====================
  
  /**
   * 分页查询表配置
   */
  getConfigPage: (params: CodeGenConfigQueryDto) => 
    apiClient.get<Page<CodeGenConfigVO>>('/api/devTableConfig/page', { params }),

  /**
   * 获取表配置详情
   */
  getConfig: (id: number) => 
    apiClient.get<CodeGenConfigVO>(`/api/devTableConfig/${id}`),

  /**
   * 根据表名获取配置
   */
  getConfigByTableName: (tableName: string) => 
    apiClient.get<CodeGenConfigVO>(`/api/devTableConfig/table/${tableName}`),

  /**
   * 创建表配置
   */
  createConfig: (data: CodeGenConfigCreateDto) => 
    apiClient.post<CodeGenConfigVO>('/api/devTableConfig', data),

  /**
   * 更新表配置
   */
  updateConfig: (data: CodeGenConfigUpdateDto) => 
    apiClient.put<boolean>('/api/devTableConfig', data),

  /**
   * 删除表配置
   */
  deleteConfig: (id: number) => 
    apiClient.delete<boolean>(`/api/devTableConfig/${id}`),

  /**
   * 根据表名创建默认配置
   */
  createTableConfig: (tableName: string) => 
    apiClient.post<TableConfigDetail>(`/api/devTableConfig/create-from-table/${tableName}`),

  /**
   * 获取完整的表配置信息（包含字段配置）
   */
  getTableConfig: (tableName: string) => 
    apiClient.get<TableConfigDetail>(`/api/devTableConfig/table/${tableName}/detail`),

  // ==================== 字段配置相关 ====================

  /**
   * 根据配置ID获取字段配置列表
   */
  getFieldConfigs: (configId: number) => 
    apiClient.get<CodeGenFieldConfig[]>(`/api/devColumnConfig/config/${configId}`),

  /**
   * 批量更新字段配置
   */
  updateFieldConfigs: (fieldConfigs: CodeGenFieldConfigUpdateDto[]) => 
    apiClient.put<boolean>('/api/devColumnConfig/batch', fieldConfigs),

  /**
   * 更新单个字段配置
   */
  updateFieldConfig: (data: CodeGenFieldConfigUpdateDto) => 
    apiClient.put<boolean>('/api/devColumnConfig', data),

  // ==================== 配置管理相关 ====================

  /**
   * 保存完整配置（表配置 + 字段配置）
   */
  saveConfig: (data: { config: CodeGenConfigUpdateDto; fieldConfigs: CodeGenFieldConfigUpdateDto[] }) => 
    apiClient.post<boolean>('/api/devTableConfig/save-complete', data),

  // ==================== 代码生成相关 ====================

  /**
   * 预览生成的代码
   */
  previewCode: (configId: number, options: GenerationOptions) => 
    apiClient.post<GenerationResult>(`/api/devTableConfig/${configId}/preview`, options),

  /**
   * 生成代码
   */
  generateCode: (configId: number, options: GenerationOptions) => 
    apiClient.post<GenerationResult>(`/api/devTableConfig/${configId}/generate`, options),

  /**
   * 下载生成的代码
   */
  downloadCode: (configId: number, options: GenerationOptions) => 
    apiClient.post(`/api/devTableConfig/${configId}/download`, options, {
      responseType: 'blob'
    }),
}