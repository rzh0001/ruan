'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { dictApi } from './dict.api'
import type { SysDict, DictQueryDto, DictCreateDto, DictUpdateDto, SysDictTreeVO } from './dict.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/modules/commons/utils/query-utils'

/**
 * 字典表格数据管理 - 使用React Query
 */
export function useDictTableData(queryParams: DictQueryDto) {
  return useQuery({
    queryKey: ['dicts', queryParams],
    queryFn: () => dictApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 获取字典树形结构
 */
export function useDictTree() {
  return useQuery({
    queryKey: ['dict-tree'],
    queryFn: () => dictApi.getTree(),
    ...defaultQueryConfig,
  })
}

/**
 * 创建字典
 */
export function useCreateDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictCreateDto) => dictApi.create(data),
    onSuccess: () => {
      toast.success('创建字典成功')
      // 刷新相关查询
      queryClient.invalidateQueries({ queryKey: ['dicts'] })
      queryClient.invalidateQueries({ queryKey: ['dict-tree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建字典失败')
    },
  })
}

/**
 * 更新字典
 */
export function useUpdateDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictUpdateDto) => dictApi.update(data),
    onSuccess: () => {
      toast.success('更新字典成功')
      // 刷新相关查询
      queryClient.invalidateQueries({ queryKey: ['dicts'] })
      queryClient.invalidateQueries({ queryKey: ['dict-tree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新字典失败')
    },
  })
}

/**
 * 删除字典
 */
export function useDeleteDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => dictApi.delete(id),
    onSuccess: () => {
      toast.success('删除字典成功')
      // 刷新相关查询
      queryClient.invalidateQueries({ queryKey: ['dicts'] })
      queryClient.invalidateQueries({ queryKey: ['dict-tree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除字典失败')
    },
  })
}

/**
 * 批量删除字典
 */
export function useBatchDeleteDicts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => dictApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个字典`)
      // 刷新相关查询
      queryClient.invalidateQueries({ queryKey: ['dicts'] })
      queryClient.invalidateQueries({ queryKey: ['dict-tree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入字典
 */
export function useImportDicts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => dictApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['dicts'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
