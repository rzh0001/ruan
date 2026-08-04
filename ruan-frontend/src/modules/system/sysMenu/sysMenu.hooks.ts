'use client'

import { useQuery } from '@tanstack/react-query'
import { sysMenuApi } from './sysMenu.api'
import type { SysMenuQueryDto, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysMenuTableData(queryParams: SysMenuQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysMenu', sysMenuApi.getList, queryParams, forceRefreshTrigger)
}

/** 菜单表树形数据管理 */
export function useSysMenuTree() {
  return useQuery({
    queryKey: ['sysMenu', 'tree'],
    queryFn: async () => {
      const response = await sysMenuApi.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}

/** 获取单个菜单表详情 */
export function useGetSysMenu(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysMenu', id],
    queryFn: () => sysMenuApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysMenu() {
  return useCreateMutation<SysMenuCreateDto>('sysMenu', '菜单表', sysMenuApi.create, [['sysMenu', 'tree']])
}

export function useUpdateSysMenu() {
  return useUpdateMutation<SysMenuUpdateDto>('sysMenu', '菜单表', sysMenuApi.update, [['sysMenu', 'tree']])
}

export function useDeleteSysMenu() {
  return useDeleteMutation('sysMenu', '菜单表', sysMenuApi.delete, [['sysMenu', 'tree']])
}

export function useBatchDeleteSysMenus() {
  return useBatchDeleteMutation('sysMenu', '菜单表', sysMenuApi.batchDelete, [['sysMenu', 'tree']])
}

export function useImportSysMenus() {
  return useImportMutation('sysMenu', sysMenuApi.import)
}
