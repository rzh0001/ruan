'use client'

import { useTableData } from '@/modules/commons/hooks/useTableData'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { sysRoleApi } from './sysRole.api'
import type { SysRole, SysRoleQueryDto, SysRoleCreateDto, SysRoleUpdateDto } from './sysRole.types'
import { toast } from 'sonner'

/**
 * 角色表格数据管理
 */
export function useSysRoleTableData(defaultParams: SysRoleQueryDto) {
  return useTableData<SysRole>(
    (params) => sysRoleApi.getList(params),
    defaultParams
  )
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
    onSuccess: () => {
      toast.success('更新角色成功')
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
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
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysRoles'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
