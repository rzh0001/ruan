'use client'

import { useState, useCallback, useEffect } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { sysRoleApi } from './sysRole.api'
import type { SysRole, SysRoleQueryDto, SysRoleCreateDto, SysRoleUpdateDto } from './sysRole.types'
import type { Page } from '@/modules/commons/types/api'
import { toast } from 'sonner'

/**
 * 角色列表查询 - 完全无缓存版本
 * 每次调用都会发送新的API请求，确保数据实时性
 */
export function useSysRoles(params: SysRoleQueryDto) {
  const [data, setData] = useState<Page<SysRole> | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const refetch = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    
    try {
      console.log('🔄 发送角色列表查询请求 (无缓存):', params)
      const response = await sysRoleApi.getList(params)
      console.log('✅ 角色列表查询成功:', response)
      // API 客户端已经处理了 Result 包装，直接使用 response.data
      setData(response.data)
      return response.data
    } catch (err) {
      const error = err as Error
      console.error('❌ 角色列表查询失败:', error)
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
 * 角色详情查询 - 完全无缓存版本
 */
export function useSysRole(id: number) {
  const [data, setData] = useState<SysRole | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const refetch = useCallback(async () => {
    if (!id) return
    
    setIsLoading(true)
    setError(null)
    
    try {
      console.log('🔄 发送角色详情查询请求 (无缓存):', id)
      const response = await sysRoleApi.getById(id)
      setData(response.data)
      return response.data
    } catch (err) {
      const error = err as Error
      console.error('❌ 角色详情查询失败:', error)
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
 * 创建角色
 */
export function useCreateSysRole() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysRoleCreateDto) => sysRoleApi.create(data),
    onSuccess: () => {
      toast.success('创建角色成功')
      // 清除所有角色相关的缓存
      queryClient.removeQueries({ queryKey: ['sysRoles'] })
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建角色失败')
    },
  })
}

/**
 * 更新角色
 */
export function useUpdateSysRole() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysRoleUpdateDto) => sysRoleApi.update(data),
    onSuccess: (_, variables) => {
      toast.success('更新角色成功')
      // 清除所有相关缓存
      queryClient.removeQueries({ queryKey: ['sysRoles'] })
      queryClient.removeQueries({ queryKey: ['sysRole', variables.id] })
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
      queryClient.invalidateQueries({ queryKey: ['sysRole', variables.id] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新角色失败')
    },
  })
}

/**
 * 删除角色
 */
export function useDeleteSysRole() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysRoleApi.delete(id),
    onSuccess: () => {
      toast.success('删除角色成功')
      // 清除所有角色相关的缓存
      queryClient.removeQueries({ queryKey: ['sysRoles'] })
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除角色失败')
    },
  })
}

/**
 * 批量删除角色
 */
export function useBatchDeleteSysRoles() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysRoleApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个角色`)
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入角色
 */
export function useImportSysRoles() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => sysRoleApi.import(file),
    onSuccess: (response) => {
      const result = response.data
      if (result.failCount > 0) {
        toast.warning(`导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`)
      } else {
        toast.success(`导入成功：${result.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}