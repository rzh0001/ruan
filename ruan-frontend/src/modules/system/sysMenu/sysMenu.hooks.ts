'use client'

import { useTableData } from '@/modules/commons/hooks/useTableData'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { sysMenuApi } from './sysMenu.api'
import type { SysMenu, SysMenuQueryDto, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'
import { toast } from 'sonner'

/**
 * 菜单表格数据管理
 */
export function useSysMenuTableData(defaultParams: SysMenuQueryDto) {
  return useTableData<SysMenu>(
    (params) => sysMenuApi.getList(params),
    defaultParams
  )
}

/**
 * 创建菜单
 */
export function useCreateSysMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysMenuCreateDto) => sysMenuApi.create(data),
    onSuccess: () => {
      toast.success('创建菜单成功')
      queryClient.invalidateQueries({ queryKey: ['sysMenus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建菜单失败')
    },
  })
}

/**
 * 更新菜单
 */
export function useUpdateSysMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysMenuUpdateDto) => sysMenuApi.update(data),
    onSuccess: () => {
      toast.success('更新菜单成功')
      queryClient.invalidateQueries({ queryKey: ['sysMenus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新菜单失败')
    },
  })
}

/**
 * 删除菜单
 */
export function useDeleteSysMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysMenuApi.delete(id),
    onSuccess: () => {
      toast.success('删除菜单成功')
      queryClient.invalidateQueries({ queryKey: ['sysMenus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除菜单失败')
    },
  })
}

/**
 * 批量删除菜单
 */
export function useBatchDeleteSysMenus() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysMenuApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个菜单`)
      queryClient.invalidateQueries({ queryKey: ['sysMenus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入菜单
 */
export function useImportSysMenus() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => sysMenuApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysMenus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
