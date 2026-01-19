'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { #(frontendEntityName)Api } from './#(frontendEntityName).api'
import type { #(entityClassName), #(frontendComponentName)QueryDto, #(frontendComponentName)CreateDto, #(frontendComponentName)UpdateDto#if(isTreeMode), #(entityClassName)TreeVO#end } from './#(frontendEntityName).types'
import { toast } from 'sonner'

/**
 * #(tableComment)列表数据管理 - 使用React Query
 */
export function use#(frontendComponentName)TableData(queryParams: #(frontendComponentName)QueryDto) {
  return useQuery({
    queryKey: ['#(frontendEntityName)', queryParams],
    queryFn: () => #(frontendEntityName)Api.getList(queryParams),
    staleTime: 30 * 1000, // 30秒内不重新获取
    refetchOnWindowFocus: false, // 避免窗口聚焦时重复请求
    refetchOnMount: false, // 避免组件挂载时重复请求
  })
}

#if(isTreeMode)
/**
 * 获取#(tableComment)树形结构
 */
export function use#(frontendComponentName)Tree() {
  return useQuery({
    queryKey: ['#(frontendEntityName)-tree'],
    queryFn: () => #(frontendEntityName)Api.getTree(),
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
    refetchOnWindowFocus: false, // 避免窗口聚焦时重复请求
    refetchOnMount: false, // 避免组件挂载时重复请求
  })
}

#end
/**
 * 创建#(tableComment)
 */
export function useCreate#(frontendComponentName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(frontendComponentName)CreateDto) => #(frontendEntityName)Api.create(data),
    onSuccess: () => {
      toast.success('创建#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)'] })
#if(isTreeMode)
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)-tree'] })
#end
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建#(tableComment)失败')
    },
  })
}

/**
 * 更新#(tableComment)
 */
export function useUpdate#(frontendComponentName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(frontendComponentName)UpdateDto) => #(frontendEntityName)Api.update(data),
    onSuccess: () => {
      toast.success('更新#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)'] })
#if(isTreeMode)
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)-tree'] })
#end
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新#(tableComment)失败')
    },
  })
}

/**
 * 删除#(tableComment)
 */
export function useDelete#(frontendComponentName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => #(frontendEntityName)Api.delete(id),
    onSuccess: () => {
      toast.success('删除#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)'] })
#if(isTreeMode)
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)-tree'] })
#end
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除#(tableComment)失败')
    },
  })
}

/**
 * 批量删除#(tableComment)
 */
export function useBatchDelete#(frontendComponentName)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => #(frontendEntityName)Api.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个#(tableComment)`)
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)'] })
#if(isTreeMode)
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)-tree'] })
#end
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入#(tableComment)
 */
export function useImport#(frontendComponentName)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => #(frontendEntityName)Api.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)'] })
#if(isTreeMode)
      queryClient.invalidateQueries({ queryKey: ['#(frontendEntityName)-tree'] })
#end
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
