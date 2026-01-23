'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { sysMenuApi } from './sysMenu.api'
import type { SysMenu, SysMenuQueryDto, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 菜单表列表数据管理 - 使用React Query
 */
export function useSysMenuTableData(queryParams: SysMenuQueryDto) {
  return useQuery({
    queryKey: ['sysMenu', queryParams],
    queryFn: () => sysMenuApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 菜单表树形数据管理
 */
export function useSysMenuTree(options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysMenu', 'tree'],
    queryFn: async () => {
      const response = await sysMenuApi.getTree()
      return response.data
    },
    enabled: options?.enabled !== false,
    ...defaultQueryConfig,
  })
}

/**
 * 获取单个菜单表详情
 */
export function useGetSysMenu(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysMenu', id],
    queryFn: () => sysMenuApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建菜单表
 */
export function useCreateSysMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysMenuCreateDto) => sysMenuApi.create(data),
    onSuccess: () => {
      toast.success('创建菜单表成功')
      queryClient.invalidateQueries({ queryKey: ['sysMenu'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建菜单表失败')
    },
  })
}

/**
 * 更新菜单表
 */
export function useUpdateSysMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysMenuUpdateDto) => sysMenuApi.update(data),
    onSuccess: () => {
      toast.success('更新菜单表成功')
      queryClient.invalidateQueries({ queryKey: ['sysMenu'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新菜单表失败')
    },
  })
}

/**
 * 删除菜单表
 */
export function useDeleteSysMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysMenuApi.delete(id),
    onSuccess: () => {
      toast.success('删除菜单表成功')
      queryClient.invalidateQueries({ queryKey: ['sysMenu'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除菜单表失败')
    },
  })
}

/**
 * 批量删除菜单表
 */
export function useBatchDeleteSysMenus() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysMenuApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个菜单表`)
      queryClient.invalidateQueries({ queryKey: ['sysMenu'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入菜单表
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
      queryClient.invalidateQueries({ queryKey: ['sysMenu'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}