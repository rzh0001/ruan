'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { tableConfigApi, columnConfigApi } from './tableConfig.api'
import type { 
  DevTableConfig, 
  TableConfigQueryDto, 
  TableConfigCreateDto, 
  TableConfigUpdateDto,
  DevColumnConfig,
  ColumnConfigQueryDto,
  ColumnConfigCreateDto,
  ColumnConfigUpdateDto
} from './tableConfig.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 开发工具表配置列表数据管理 - 使用React Query
 */
export function useTableConfigTableData(queryParams: TableConfigQueryDto) {
  return useQuery({
    queryKey: ['tableConfig', queryParams],
    queryFn: () => tableConfigApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 获取单个表配置详情
 */
export function useGetTableConfig(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['tableConfig', id],
    queryFn: () => tableConfigApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建开发工具表配置
 */
export function useCreateTableConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: TableConfigCreateDto) => tableConfigApi.create(data),
    onSuccess: () => {
      toast.success('创建开发工具表配置成功')
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建开发工具表配置失败')
    },
  })
}

/**
 * 更新开发工具表配置
 */
export function useUpdateTableConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: TableConfigUpdateDto) => tableConfigApi.update(data),
    onSuccess: () => {
      toast.success('更新开发工具表配置成功')
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新开发工具表配置失败')
    },
  })
}

/**
 * 删除开发工具表配置
 */
export function useDeleteTableConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => tableConfigApi.delete(id),
    onSuccess: () => {
      toast.success('删除开发工具表配置成功')
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除开发工具表配置失败')
    },
  })
}

/**
 * 批量删除开发工具表配置
 */
export function useBatchDeleteTableConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => tableConfigApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个开发工具表配置`)
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入开发工具表配置
 */
export function useImportTableConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => tableConfigApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}

// ==================== 字段配置相关 Hooks ====================

/**
 * 开发工具字段配置列表数据管理 - 使用React Query（全部数据，不分页）
 */
export function useColumnConfigTableData(queryParams: ColumnConfigQueryDto) {
  return useQuery({
    queryKey: ['columnConfig', queryParams],
    queryFn: () => columnConfigApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 创建开发工具字段配置
 */
export function useCreateColumnConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: ColumnConfigCreateDto) => columnConfigApi.create(data),
    onSuccess: () => {
      toast.success('创建开发工具字段配置成功')
      queryClient.invalidateQueries({ queryKey: ['columnConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建开发工具字段配置失败')
    },
  })
}

/**
 * 更新开发工具字段配置
 */
export function useUpdateColumnConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: ColumnConfigUpdateDto) => columnConfigApi.update(data),
    onSuccess: () => {
      toast.success('更新开发工具字段配置成功')
      queryClient.invalidateQueries({ queryKey: ['columnConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新开发工具字段配置失败')
    },
  })
}

/**
 * 删除开发工具字段配置
 */
export function useDeleteColumnConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => columnConfigApi.delete(id),
    onSuccess: () => {
      toast.success('删除开发工具字段配置成功')
      queryClient.invalidateQueries({ queryKey: ['columnConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除开发工具字段配置失败')
    },
  })
}

/**
 * 批量删除开发工具字段配置
 */
export function useBatchDeleteColumnConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => columnConfigApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个开发工具字段配置`)
      queryClient.invalidateQueries({ queryKey: ['columnConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入开发工具字段配置
 */
export function useImportColumnConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => columnConfigApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['columnConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}

/**
 * 获取可用的数据库表列表（用于表选择器）
 */
export function useAvailableTables() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['database', 'tables'],
    queryFn: () => tableConfigApi.getAvailableTables(),
    ...defaultQueryConfig,
  })
  
  return {
    availableTables: data?.data || [],
    loading: isLoading,
    error
  }
}

/**
 * 获取指定表的字段信息（用于子表关联字段选择）
 */
export function useTableColumns(tableName: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['database', 'table-columns', tableName],
    queryFn: () => tableConfigApi.getTableColumns(tableName),
    enabled: options?.enabled !== false && !!tableName,
    ...defaultQueryConfig,
  })
}

/**
 * 生成默认表配置
 */
export function useGenerateDefaultConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (tableName: string) => tableConfigApi.generateDefaultConfig(tableName),
    onSuccess: (result) => {
      toast.success(`成功为表 "${result.data.tableName}" 生成默认配置`)
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '生成默认配置失败')
    },
  })
}
