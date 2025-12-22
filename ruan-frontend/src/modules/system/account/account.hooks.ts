'use client'

import { useState, useCallback, useEffect } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { accountsApi } from './account.api'
import type { SysAccount, SysAccountQueryDto, SysAccountCreateDto, SysAccountUpdateDto } from './account.types'
import type { Page } from '@/modules/commons/types/api'
import { toast } from 'sonner'

/**
 * 账户列表查询 - 完全无缓存版本
 * 每次调用都会发送新的API请求，确保数据实时性
 */
export function useAccounts(params: SysAccountQueryDto) {
  const [data, setData] = useState<Page<SysAccount> | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const refetch = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    
    try {
      console.log('🔄 发送账户列表查询请求 (无缓存):', params)
      const result = await accountsApi.getList(params)
      // API客户端的响应拦截器已经处理了Result包装，直接使用data
      setData(result.data)
      return result.data
    } catch (err) {
      const error = err as Error
      console.error('❌ 账户列表查询失败:', error)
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
 * 账户详情查询 - 完全无缓存版本
 */
export function useAccount(id: number) {
  const [data, setData] = useState<SysAccount | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const refetch = useCallback(async () => {
    if (!id) return
    
    setIsLoading(true)
    setError(null)
    
    try {
      console.log('🔄 发送账户详情查询请求 (无缓存):', id)
      const result = await accountsApi.getById(id)
      // API客户端的响应拦截器已经处理了Result包装，直接使用data
      setData(result.data)
      return result.data
    } catch (err) {
      const error = err as Error
      console.error('❌ 账户详情查询失败:', error)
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
 * 创建账户
 */
export function useCreateAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysAccountCreateDto) => accountsApi.create(data),
    onSuccess: () => {
      toast.success('创建账户成功')
      // 清除所有账户相关的缓存
      queryClient.removeQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建账户失败')
    },
  })
}

/**
 * 更新账户
 */
export function useUpdateAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysAccountUpdateDto) => accountsApi.update(data),
    onSuccess: (_, variables) => {
      toast.success('更新账户成功')
      // 清除所有相关缓存
      queryClient.removeQueries({ queryKey: ['accounts'] })
      queryClient.removeQueries({ queryKey: ['account', variables.id] })
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['account', variables.id] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新账户失败')
    },
  })
}

/**
 * 删除账户
 */
export function useDeleteAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => accountsApi.delete(id),
    onSuccess: () => {
      toast.success('删除账户成功')
      // 清除所有账户相关的缓存
      queryClient.removeQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除账户失败')
    },
  })
}

/**
 * 批量删除账户
 */
export function useBatchDeleteAccounts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => accountsApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个账户`)
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}