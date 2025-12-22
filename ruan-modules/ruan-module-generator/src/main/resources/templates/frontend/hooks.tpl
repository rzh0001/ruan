'use client'

import { useState, useCallback, useEffect } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { #(entityName)Api } from './#(entityName).api'
import type { #(entityClassName)QueryDto, #(entityClassName)CreateDto, #(entityClassName)UpdateDto } from './#(entityName).types'
import { toast } from 'sonner'

/**
 * #(tableComment)列表查询 - 完全无缓存版本
 * 每次调用都会发送新的API请求，确保数据实时性
 */
export function use#(entityClassName)s(params: #(entityClassName)QueryDto) {
  const [data, setData] = useState<Awaited<ReturnType<typeof #(entityName)Api.getList>> | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const refetch = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    
    try {
      console.log('🔄 发送#(tableComment)列表查询请求 (无缓存):', params)
      const result = await #(entityName)Api.getList(params)
      setData(result)
      return result
    } catch (err) {
      const error = err as Error
      console.error('❌ #(tableComment)列表查询失败:', error)
      setError(error)
      // 不再抛出错误，让页面正常渲染
      return null
    } finally {
      setIsLoading(false)
    }
  }, [params])

  // 当参数变化时自动重新查询
  useEffect(() => {
    refetch()
  }, [refetch])

  return {
    data,
    isLoading,
    error,
    refetch,
  }
}

/**
 * #(tableComment)详情查询 - 完全无缓存版本
 */
export function use#(entityClassName)(id: number) {
  const [data, setData] = useState<Awaited<ReturnType<typeof #(entityName)Api.getById>> | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const refetch = useCallback(async () => {
    if (!id) return
    
    setIsLoading(true)
    setError(null)
    
    try {
      console.log('🔄 发送#(tableComment)详情查询请求 (无缓存):', id)
      const result = await #(entityName)Api.getById(id)
      setData(result)
      return result
    } catch (err) {
      const error = err as Error
      console.error('❌ #(tableComment)详情查询失败:', error)
      setError(error)
      // 不再抛出错误，让页面正常渲染
      return null
    } finally {
      setIsLoading(false)
    }
  }, [id])

  // 当ID变化时自动重新查询
  useEffect(() => {
    if (id) {
      refetch()
    }
  }, [id, refetch])

  return {
    data,
    isLoading,
    error,
    refetch,
  }
}

/**
 * 创建#(tableComment)
 */
export function useCreate#(entityClassName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(entityClassName)CreateDto) => #(entityName)Api.create(data),
    onSuccess: () => {
      toast.success('创建#(tableComment)成功')
      // 清除所有#(tableComment)相关的缓存
      queryClient.removeQueries({ queryKey: ['#(entityName)s'] })
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建#(tableComment)失败')
    },
  })
}

/**
 * 更新#(tableComment)
 */
export function useUpdate#(entityClassName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(entityClassName)UpdateDto) => #(entityName)Api.update(data),
    onSuccess: (_, variables) => {
      toast.success('更新#(tableComment)成功')
      // 清除所有相关缓存
      queryClient.removeQueries({ queryKey: ['#(entityName)s'] })
      queryClient.removeQueries({ queryKey: ['#(entityName)', variables.id] })
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
      queryClient.invalidateQueries({ queryKey: ['#(entityName)', variables.id] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新#(tableComment)失败')
    },
  })
}

/**
 * 删除#(tableComment)
 */
export function useDelete#(entityClassName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => #(entityName)Api.delete(id),
    onSuccess: () => {
      toast.success('删除#(tableComment)成功')
      // 清除所有#(tableComment)相关的缓存
      queryClient.removeQueries({ queryKey: ['#(entityName)s'] })
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除#(tableComment)失败')
    },
  })
}

/**
 * 批量删除#(tableComment)
 */
export function useBatchDelete#(entityClassName)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => #(entityName)Api.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个#(tableComment)`)
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入#(tableComment)
 */
export function useImport#(entityClassName)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => #(entityName)Api.import(file),
    onSuccess: (result) => {
      if (result.failCount > 0) {
        toast.warning(`导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`)
      } else {
        toast.success(`导入成功：${result.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}