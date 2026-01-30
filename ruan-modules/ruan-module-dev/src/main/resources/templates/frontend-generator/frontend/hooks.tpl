'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { #(entityName)Api } from './#(entityName).api'
import type { #(className), #(className)QueryDto, #(className)CreateDto, #(className)UpdateDto } from './#(entityName).types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'

/**
 * #(tableComment)列表数据管理 - 使用React Query
 * 支持手动触发刷新，即使参数相同也会重新请求
 */
export function use#(className)TableData(queryParams: #(className)QueryDto, forceRefreshTrigger?: number) {
  return useTableData(
    '#(entityName)',
    #(entityName)Api.getList,
    queryParams,
    forceRefreshTrigger
  )
}

#if(isTreeStructure)
/**
 * #(tableComment)树形数据管理
 */
export function use#(className)Tree() {
  return useQuery({
    queryKey: ['#(entityName)', 'tree'],
    queryFn: async () => {
      const response = await #(entityName)Api.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}
#end

/**
 * 获取单个#(tableComment)详情
 */
export function useGet#(className)(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['#(entityName)', id],
    queryFn: () => #(entityName)Api.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建#(tableComment)
 */
export function useCreate#(className)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(className)CreateDto) => #(entityName)Api.create(data),
    onSuccess: () => {
      toast.success('创建#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(entityName)'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建#(tableComment)失败')
    },
  })
}

/**
 * 更新#(tableComment)
 */
export function useUpdate#(className)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(className)UpdateDto) => #(entityName)Api.update(data),
    onSuccess: () => {
      toast.success('更新#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(entityName)'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新#(tableComment)失败')
    },
  })
}

/**
 * 删除#(tableComment)
 */
export function useDelete#(className)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => #(entityName)Api.delete(id),
    onSuccess: () => {
      toast.success('删除#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(entityName)'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除#(tableComment)失败')
    },
  })
}

/**
 * 批量删除#(tableComment)
 */
export function useBatchDelete#(className)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => #(entityName)Api.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个#(tableComment)`)
      queryClient.invalidateQueries({ queryKey: ['#(entityName)'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入#(tableComment)
 */
export function useImport#(className)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => #(entityName)Api.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['#(entityName)'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}