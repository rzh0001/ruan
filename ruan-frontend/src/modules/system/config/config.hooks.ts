'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { configApi } from './config.api'
import type { SysConfig, ConfigQueryDto, ConfigCreateDto, ConfigUpdateDto} from './config.types'
import { toast } from 'sonner'

/**
 * 系统配置列表数据管理 - 使用React Query
 */
export function useConfigTableData(queryParams: ConfigQueryDto) {
  return useQuery({
    queryKey: ['config', queryParams],
    queryFn: () => configApi.getList(queryParams),
    staleTime: 30 * 1000, // 30秒内不重新获取
  })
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
