'use client'

import { useMutation, useQueryClient } from '@tanstack/react-query'
import { configApi } from './config.api'
import type { ConfigQueryDto, ConfigCreateDto, ConfigUpdateDto } from './config.types'
import { toast } from 'sonner'
import { useTableData } from '@/hooks/useTableData'

/**
 * 系统配置列表数据管理 - 使用React Query
 * 支持防抖和手动触发刷新
 */
export function useConfigTableData(queryParams: ConfigQueryDto, forceRefreshTrigger?: number) {
  return useTableData('config', configApi.getList, queryParams, forceRefreshTrigger)
}

/**
 * 创建系统配置
 */
export function useCreateConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: ConfigCreateDto) => configApi.create(data),
    onSuccess: () => {
      toast.success('创建系统配置成功')
      queryClient.invalidateQueries({ queryKey: ['config'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建系统配置失败')
    },
  })
}

/**
 * 更新系统配置
 */
export function useUpdateConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: ConfigUpdateDto) => configApi.update(data),
    onSuccess: () => {
      toast.success('更新系统配置成功')
      queryClient.invalidateQueries({ queryKey: ['config'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新系统配置失败')
    },
  })
}

/**
 * 删除系统配置
 */
export function useDeleteConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => configApi.delete(id),
    onSuccess: () => {
      toast.success('删除系统配置成功')
      queryClient.invalidateQueries({ queryKey: ['config'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除系统配置失败')
    },
  })
}

/**
 * 批量删除系统配置
 */
export function useBatchDeleteConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => configApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个系统配置`)
      queryClient.invalidateQueries({ queryKey: ['config'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入系统配置
 */
export function useImportConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => configApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['config'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
