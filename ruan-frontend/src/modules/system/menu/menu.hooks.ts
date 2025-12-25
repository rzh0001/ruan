'use client'

import { useTableData } from '@/modules/commons/hooks/useTableData'
import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { menuApi } from './menu.api'
import type { SysMenu, MenuQueryDto, MenuCreateDto, MenuUpdateDto, SysMenuTreeVO } from './menu.types'
import { toast } from 'sonner'

/**
 * 菜单表格数据管理
 */
export function useMenuTableData(defaultParams: MenuQueryDto) {
  return useTableData<SysMenu>(
    (params) => menuApi.getList(params),
    defaultParams
  )
}

/**
 * 获取菜单树形结构
 */
export function useMenuTree() {
  return useQuery({
    queryKey: ['menu-tree'],
    queryFn: () => menuApi.getTree(),
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
  })
}

/**
 * 创建菜单
 */
export function useCreateMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: MenuCreateDto) => menuApi.create(data),
    onSuccess: () => {
      toast.success('创建菜单成功')
      queryClient.invalidateQueries({ queryKey: ['menus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建菜单失败')
    },
  })
}

/**
 * 更新菜单
 */
export function useUpdateMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: MenuUpdateDto) => menuApi.update(data),
    onSuccess: () => {
      toast.success('更新菜单成功')
      queryClient.invalidateQueries({ queryKey: ['menus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新菜单失败')
    },
  })
}

/**
 * 删除菜单
 */
export function useDeleteMenu() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => menuApi.delete(id),
    onSuccess: () => {
      toast.success('删除菜单成功')
      queryClient.invalidateQueries({ queryKey: ['menus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除菜单失败')
    },
  })
}

/**
 * 批量删除菜单
 */
export function useBatchDeleteMenus() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => menuApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个菜单`)
      queryClient.invalidateQueries({ queryKey: ['menus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 获取菜单详情
 */
export function useMenuDetail(id?: number) {
  return useQuery({
    queryKey: ['menu-detail', id],
    queryFn: () => menuApi.getById(id!),
    enabled: !!id,
  })
}

/**
 * 导入菜单
 */
export function useImportMenus() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => menuApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['menus'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
