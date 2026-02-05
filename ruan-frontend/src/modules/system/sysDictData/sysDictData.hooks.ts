'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { sysDictDataApi } from './sysDictData.api'
import type { SysDictData, SysDictDataQueryDto, SysDictDataCreateDto, SysDictDataUpdateDto } from './sysDictData.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'

/**
 * 字典数据表列表数据管理 - 使用React Query
 * 支持手动触发刷新，即使参数相同也会重新请求
 */
export function useSysDictDataTableData(queryParams: SysDictDataQueryDto, forceRefreshTrigger?: number) {
  return useTableData(
    'sysDictData',
    sysDictDataApi.getList,
    queryParams,
    forceRefreshTrigger
  )
}

/**
 * 字典数据表树形数据管理
 */
export function useSysDictDataTree() {
  return useQuery({
    queryKey: ['sysDictData', 'tree'],
    queryFn: async () => {
      const response = await sysDictDataApi.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}

/**
 * 获取单个字典数据表详情
 */
export function useGetSysDictData(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDictData', id],
    queryFn: () => sysDictDataApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建字典数据表
 */
export function useCreateSysDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDictDataCreateDto) => sysDictDataApi.create(data),
    onSuccess: () => {
      toast.success('创建字典数据表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDictData'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建字典数据表失败')
    },
  })
}

/**
 * 更新字典数据表
 */
export function useUpdateSysDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDictDataUpdateDto) => sysDictDataApi.update(data),
    onSuccess: () => {
      toast.success('更新字典数据表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDictData'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新字典数据表失败')
    },
  })
}

/**
 * 删除字典数据表
 */
export function useDeleteSysDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysDictDataApi.delete(id),
    onSuccess: () => {
      toast.success('删除字典数据表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDictData'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除字典数据表失败')
    },
  })
}

/**
 * 批量删除字典数据表
 */
export function useBatchDeleteSysDictDatas() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysDictDataApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个字典数据表`)
      queryClient.invalidateQueries({ queryKey: ['sysDictData'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入字典数据表
 */
export function useImportSysDictDatas() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => sysDictDataApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysDictData'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}