'use client'

import { useMutation, useQueryClient } from '@tanstack/react-query'
import { roleApi } from './role.api'
import type { RoleQueryDto, RoleCreateDto, RoleUpdateDto } from './role.types'
import { toast } from 'sonner'
import { useTableData } from '@/hooks/useTableData'

/**
 * 角色列表数据管理 - 使用React Query
 * 支持防抖和手动触发刷新
 */
export function useRoleTableData(queryParams: RoleQueryDto, forceRefreshTrigger?: number) {
  return useTableData('role', roleApi.getList, queryParams, forceRefreshTrigger)
}

/**
 * 创建角色
 */
export function useCreateRole() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: RoleCreateDto) => roleApi.create(data),
    onSuccess: () => {
      toast.success('创建角色成功')
      queryClient.invalidateQueries({ queryKey: ['role'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建角色失败')
    },
  })
}

/**
 * 更新角色
 */
export function useUpdateRole() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: RoleUpdateDto) => roleApi.update(data),
    onSuccess: () => {
      toast.success('更新角色成功')
      queryClient.invalidateQueries({ queryKey: ['role'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新角色失败')
    },
  })
}

/**
 * 删除角色
 */
export function useDeleteRole() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => roleApi.delete(id),
    onSuccess: () => {
      toast.success('删除角色成功')
      queryClient.invalidateQueries({ queryKey: ['role'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除角色失败')
    },
  })
}

/**
 * 批量删除角色
 */
export function useBatchDeleteRoles() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => roleApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个角色`)
      queryClient.invalidateQueries({ queryKey: ['role'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入角色
 */
export function useImportRoles() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => roleApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['role'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
