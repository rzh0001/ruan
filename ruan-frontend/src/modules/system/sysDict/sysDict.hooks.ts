'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { sysDictApi } from './sysDict.api'
import type { SysDictQueryDto, SysDictCreateDto, SysDictUpdateDto } from './sysDict.types'
import { toast } from 'sonner'
import { useTableData } from '@/hooks/useTableData'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 字典表列表数据管理 - 使用React Query
 * 支持防抖和手动触发刷新
 */
export function useSysDictTableData(queryParams: SysDictQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDict', sysDictApi.getList, queryParams, forceRefreshTrigger)
}


/**
 * 获取单个字典表详情
 */
export function useGetSysDict(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDict', id],
    queryFn: () => sysDictApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建字典表
 */
export function useCreateSysDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDictCreateDto) => sysDictApi.create(data),
    onSuccess: () => {
      toast.success('创建字典表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDict'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建字典表失败')
    },
  })
}

/**
 * 更新字典表
 */
export function useUpdateSysDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDictUpdateDto) => sysDictApi.update(data),
    onSuccess: () => {
      toast.success('更新字典表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDict'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新字典表失败')
    },
  })
}

/**
 * 删除字典表
 */
export function useDeleteSysDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysDictApi.delete(id),
    onSuccess: () => {
      toast.success('删除字典表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDict'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除字典表失败')
    },
  })
}

/**
 * 批量删除字典表
 */
export function useBatchDeleteSysDicts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysDictApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个字典表`)
      queryClient.invalidateQueries({ queryKey: ['sysDict'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入字典表
 */
export function useImportSysDicts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => sysDictApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysDict'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}