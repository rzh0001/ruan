'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { columnConfigApi } from './columnConfig.api'
import type { DevColumnConfig, ColumnConfigQueryDto, ColumnConfigCreateDto, ColumnConfigUpdateDto} from './columnConfig.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/modules/commons/utils/query-utils'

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
