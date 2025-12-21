'use client'

import { useState, useCallback, useEffect } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import type { BaseQuery } from '../types/api'

/**
 * CRUD API 接口定义
 */
export interface CrudApi<T, TQuery extends BaseQuery, TCreate, TUpdate> {
  getList: (params: TQuery) => Promise<{ data: { records: T[], totalRow: number } }>
  getById: (id: number) => Promise<{ data: T }>
  create: (data: TCreate) => Promise<{ data: T }>
  update: (data: TUpdate) => Promise<{ data: T }>
  delete: (id: number) => Promise<{ data: boolean }>
  batchDelete: (ids: number[]) => Promise<{ data: boolean }>
}

/**
 * CRUD 数据查询配置
 */
export interface CrudDataConfig<T, TQuery extends BaseQuery, TCreate, TUpdate> {
  api: CrudApi<T, TQuery, TCreate, TUpdate>
  queryKey: string
  enableCache?: boolean
  onSuccess?: {
    create?: (data: T) => void
    update?: (data: T) => void
    delete?: () => void
    batchDelete?: (count: number) => void
  }
  onError?: {
    create?: (error: Error) => void
    update?: (error: Error) => void
    delete?: (error: Error) => void
    batchDelete?: (error: Error) => void
    query?: (error: Error) => void
  }
}

/**
 * 通用 CRUD 数据查询 Hook
 * 
 * 提供统一的数据查询、创建、更新、删除功能
 * 支持缓存控制、错误处理、成功回调等
 */
export function useCrudData<T, TQuery extends BaseQuery, TCreate, TUpdate>(
  config: CrudDataConfig<T, TQuery, TCreate, TUpdate>
) {
  const { api, queryKey, enableCache = false, onSuccess, onError } = config
  const queryClient = useQueryClient()

  /**
   * 列表查询 Hook
   */
  const useList = (params: TQuery) => {
    const [data, setData] = useState<Awaited<ReturnType<typeof api.getList>> | null>(null)
    const [isLoading, setIsLoading] = useState(false)
    const [error, setError] = useState<Error | null>(null)

    const refetch = useCallback(async () => {
      setIsLoading(true)
      setError(null)
      
      try {
        console.log(`🔄 发送${queryKey}列表查询请求:`, params)
        const result = await api.getList(params)
        setData(result)
        return result
      } catch (err) {
        const error = err as Error
        console.error(`❌ ${queryKey}列表查询失败:`, error)
        setError(error)
        onError?.query?.(error)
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
   * 详情查询 Hook
   */
  const useDetail = (id: number) => {
    const [data, setData] = useState<Awaited<ReturnType<typeof api.getById>> | null>(null)
    const [isLoading, setIsLoading] = useState(false)
    const [error, setError] = useState<Error | null>(null)

    const refetch = useCallback(async () => {
      if (!id) return
      
      setIsLoading(true)
      setError(null)
      
      try {
        console.log(`🔄 发送${queryKey}详情查询请求:`, id)
        const result = await api.getById(id)
        setData(result)
        return result
      } catch (err) {
        const error = err as Error
        console.error(`❌ ${queryKey}详情查询失败:`, error)
        setError(error)
        onError?.query?.(error)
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
   * 创建 Hook
   */
  const useCreate = () => {
    return useMutation({
      mutationFn: (data: TCreate) => api.create(data),
      onSuccess: (result) => {
        toast.success(`创建${queryKey}成功`)
        onSuccess?.create?.(result.data)
        
        // 清除缓存
        if (enableCache) {
          queryClient.removeQueries({ queryKey: [queryKey] })
          queryClient.invalidateQueries({ queryKey: [queryKey] })
        }
      },
      onError: (error: Error) => {
        toast.error(error.message || `创建${queryKey}失败`)
        onError?.create?.(error)
      },
    })
  }

  /**
   * 更新 Hook
   */
  const useUpdate = () => {
    return useMutation({
      mutationFn: (data: TUpdate) => api.update(data),
      onSuccess: (result, variables) => {
        toast.success(`更新${queryKey}成功`)
        onSuccess?.update?.(result.data)
        
        // 清除缓存
        if (enableCache) {
          queryClient.removeQueries({ queryKey: [queryKey] })
          queryClient.removeQueries({ queryKey: [queryKey, (variables as any).id] })
          queryClient.invalidateQueries({ queryKey: [queryKey] })
          queryClient.invalidateQueries({ queryKey: [queryKey, (variables as any).id] })
        }
      },
      onError: (error: Error) => {
        toast.error(error.message || `更新${queryKey}失败`)
        onError?.update?.(error)
      },
    })
  }

  /**
   * 删除 Hook
   */
  const useDelete = () => {
    return useMutation({
      mutationFn: (id: number) => api.delete(id),
      onSuccess: () => {
        toast.success(`删除${queryKey}成功`)
        onSuccess?.delete?.()
        
        // 清除缓存
        if (enableCache) {
          queryClient.removeQueries({ queryKey: [queryKey] })
          queryClient.invalidateQueries({ queryKey: [queryKey] })
        }
      },
      onError: (error: Error) => {
        toast.error(error.message || `删除${queryKey}失败`)
        onError?.delete?.(error)
      },
    })
  }

  /**
   * 批量删除 Hook
   */
  const useBatchDelete = () => {
    return useMutation({
      mutationFn: (ids: number[]) => api.batchDelete(ids),
      onSuccess: (_, variables) => {
        toast.success(`成功删除 ${variables.length} 个${queryKey}`)
        onSuccess?.batchDelete?.(variables.length)
        
        // 清除缓存
        if (enableCache) {
          queryClient.invalidateQueries({ queryKey: [queryKey] })
        }
      },
      onError: (error: Error) => {
        toast.error(error.message || `批量删除${queryKey}失败`)
        onError?.batchDelete?.(error)
      },
    })
  }

  return {
    useList,
    useDetail,
    useCreate,
    useUpdate,
    useDelete,
    useBatchDelete,
  }
}

/**
 * 创建 CRUD 数据配置的辅助函数
 */
export function createCrudDataConfig<T, TQuery extends BaseQuery, TCreate, TUpdate>(
  config: CrudDataConfig<T, TQuery, TCreate, TUpdate>
): CrudDataConfig<T, TQuery, TCreate, TUpdate> {
  return config
}