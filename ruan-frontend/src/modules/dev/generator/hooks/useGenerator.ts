import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { generatorApi } from '../api'
import type { 
  CodeGenConfigQueryDto,
  CodeGenConfigCreateDto,
  CodeGenConfigUpdateDto,
  CodeGenFieldConfigUpdateDto,
  GenerationOptions
} from '../types'

/**
 * 分页查询表配置
 */
export function useConfigPage(params: CodeGenConfigQueryDto) {
  return useQuery({
    queryKey: ['generator', 'config-page', params],
    queryFn: () => generatorApi.getConfigPage(params),
  })
}

/**
 * 获取表配置详情
 */
export function useConfig(id: number, enabled = true) {
  return useQuery({
    queryKey: ['generator', 'config', id],
    queryFn: () => generatorApi.getConfig(id),
    enabled: enabled && !!id,
  })
}

/**
 * 根据表名获取配置
 */
export function useConfigByTableName(tableName: string, enabled = true) {
  return useQuery({
    queryKey: ['generator', 'config-by-table', tableName],
    queryFn: () => generatorApi.getConfigByTableName(tableName),
    enabled: enabled && !!tableName,
  })
}

/**
 * 获取完整的表配置信息
 */
export function useTableConfig(tableName: string, enabled = true) {
  return useQuery({
    queryKey: ['generator', 'table-config', tableName],
    queryFn: () => generatorApi.getTableConfig(tableName),
    enabled: enabled && !!tableName,
  })
}

/**
 * 获取字段配置列表
 */
export function useFieldConfigs(configId: number, enabled = true) {
  return useQuery({
    queryKey: ['generator', 'field-configs', configId],
    queryFn: () => generatorApi.getFieldConfigs(configId),
    enabled: enabled && !!configId,
  })
}

/**
 * 创建表配置
 */
export function useCreateConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CodeGenConfigCreateDto) => generatorApi.createConfig(data),
    onSuccess: () => {
      toast.success('创建配置成功')
      queryClient.invalidateQueries({ queryKey: ['generator', 'config-page'] })
    },
    onError: (error: any) => {
      toast.error('创建配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 根据表名创建默认配置
 */
export function useCreateTableConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (tableName: string) => generatorApi.createTableConfig(tableName),
    onSuccess: (_, tableName) => {
      toast.success('创建表配置成功')
      queryClient.invalidateQueries({ queryKey: ['generator', 'table-config', tableName] })
      queryClient.invalidateQueries({ queryKey: ['generator', 'config-by-table', tableName] })
    },
    onError: (error: any) => {
      toast.error('创建表配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 更新表配置
 */
export function useUpdateConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CodeGenConfigUpdateDto) => generatorApi.updateConfig(data),
    onSuccess: (_, data) => {
      toast.success('更新配置成功')
      queryClient.invalidateQueries({ queryKey: ['generator', 'config', data.id] })
      queryClient.invalidateQueries({ queryKey: ['generator', 'config-page'] })
      queryClient.invalidateQueries({ queryKey: ['generator', 'table-config', data.tableName] })
    },
    onError: (error: any) => {
      toast.error('更新配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 删除表配置
 */
export function useDeleteConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => generatorApi.deleteConfig(id),
    onSuccess: () => {
      toast.success('删除配置成功')
      queryClient.invalidateQueries({ queryKey: ['generator', 'config-page'] })
    },
    onError: (error: any) => {
      toast.error('删除配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 更新字段配置
 */
export function useUpdateFieldConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CodeGenFieldConfigUpdateDto) => generatorApi.updateFieldConfig(data),
    onSuccess: (_, data) => {
      toast.success('更新字段配置成功')
      queryClient.invalidateQueries({ queryKey: ['generator', 'field-configs', data.configId] })
    },
    onError: (error: any) => {
      toast.error('更新字段配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 批量更新字段配置
 */
export function useUpdateFieldConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (fieldConfigs: CodeGenFieldConfigUpdateDto[]) => 
      generatorApi.updateFieldConfigs(fieldConfigs),
    onSuccess: (_, fieldConfigs) => {
      toast.success('批量更新字段配置成功')
      // 获取所有涉及的configId并刷新缓存
      const configIds = [...new Set(fieldConfigs.map(f => f.configId))]
      configIds.forEach(configId => {
        queryClient.invalidateQueries({ queryKey: ['generator', 'field-configs', configId] })
      })
    },
    onError: (error: any) => {
      toast.error('批量更新字段配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 保存完整配置
 */
export function useSaveConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: { 
      config: CodeGenConfigUpdateDto
      fieldConfigs: CodeGenFieldConfigUpdateDto[] 
    }) => generatorApi.saveConfig(data),
    onSuccess: (_, { config }) => {
      toast.success('保存配置成功')
      queryClient.invalidateQueries({ queryKey: ['generator', 'config', config.id] })
      queryClient.invalidateQueries({ queryKey: ['generator', 'table-config', config.tableName] })
      queryClient.invalidateQueries({ queryKey: ['generator', 'field-configs', config.id] })
    },
    onError: (error: any) => {
      toast.error('保存配置失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 预览代码
 */
export function usePreviewCode() {
  return useMutation({
    mutationFn: ({ configId, options }: { configId: number; options: GenerationOptions }) => 
      generatorApi.previewCode(configId, options),
    onError: (error: any) => {
      toast.error('预览代码失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 生成代码
 */
export function useGenerateCode() {
  return useMutation({
    mutationFn: ({ configId, options }: { configId: number; options: GenerationOptions }) => 
      generatorApi.generateCode(configId, options),
    onSuccess: () => {
      toast.success('代码生成成功')
    },
    onError: (error: any) => {
      toast.error('代码生成失败: ' + (error.message || '未知错误'))
    },
  })
}

/**
 * 下载代码
 */
export function useDownloadCode() {
  return useMutation({
    mutationFn: ({ configId, options }: { configId: number; options: GenerationOptions }) => 
      generatorApi.downloadCode(configId, options),
    onSuccess: () => {
      toast.success('代码下载成功')
    },
    onError: (error: any) => {
      toast.error('代码下载失败: ' + (error.message || '未知错误'))
    },
  })
}