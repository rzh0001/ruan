'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { globalConfigApi } from './globalConfig.api'
import type { DevGlobalConfig, GlobalConfigQueryDto, GlobalConfigCreateDto, GlobalConfigUpdateDto} from './globalConfig.types'
import { toast } from 'sonner'

/**
 * 开发工具全局配置列表数据管理 - 使用React Query
 */
export function useGlobalConfigTableData(queryParams: GlobalConfigQueryDto) {
  return useQuery({
    queryKey: ['globalConfig', queryParams],
    queryFn: () => globalConfigApi.getList(queryParams),
    staleTime: 30 * 1000, // 30秒内不重新获取
  })
}

/**
 * 创建开发工具全局配置
 */
export function useCreateGlobalConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: GlobalConfigCreateDto) => globalConfigApi.create(data),
    onSuccess: () => {
      toast.success('创建开发工具全局配置成功')
      queryClient.invalidateQueries({ queryKey: ['globalConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建开发工具全局配置失败')
    },
  })
}

/**
 * 更新开发工具全局配置
 */
export function useUpdateGlobalConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: GlobalConfigUpdateDto) => globalConfigApi.update(data),
    onSuccess: () => {
      toast.success('更新开发工具全局配置成功')
      queryClient.invalidateQueries({ queryKey: ['globalConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新开发工具全局配置失败')
    },
  })
}

/**
 * 删除开发工具全局配置
 */
export function useDeleteGlobalConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => globalConfigApi.delete(id),
    onSuccess: () => {
      toast.success('删除开发工具全局配置成功')
      queryClient.invalidateQueries({ queryKey: ['globalConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除开发工具全局配置失败')
    },
  })
}

/**
 * 批量删除开发工具全局配置
 */
export function useBatchDeleteGlobalConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => globalConfigApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个开发工具全局配置`)
      queryClient.invalidateQueries({ queryKey: ['globalConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入开发工具全局配置
 */
export function useImportGlobalConfigs() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => globalConfigApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['globalConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
