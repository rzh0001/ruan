'use client'

import { useQuery } from '@tanstack/react-query'
import { sysDeptApi } from './sysDept.api'
import type { SysDeptQueryDto, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysDeptTableData(queryParams: SysDeptQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDept', sysDeptApi.getList, queryParams, forceRefreshTrigger)
}

/** 部门表树形数据管理 */
export function useSysDeptTree() {
  return useQuery({
    queryKey: ['sysDept', 'tree'],
    queryFn: async () => {
      const response = await sysDeptApi.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}

/** 获取单个部门表详情 */
export function useGetSysDept(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDept', id],
    queryFn: () => sysDeptApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysDept() {
  return useCreateMutation<SysDeptCreateDto>('sysDept', '部门表', sysDeptApi.create, [['sysDept', 'tree']])
}

export function useUpdateSysDept() {
  return useUpdateMutation<SysDeptUpdateDto>('sysDept', '部门表', sysDeptApi.update, [['sysDept', 'tree']])
}

export function useDeleteSysDept() {
  return useDeleteMutation('sysDept', '部门表', sysDeptApi.delete, [['sysDept', 'tree']])
}

export function useBatchDeleteSysDepts() {
  return useBatchDeleteMutation('sysDept', '部门表', sysDeptApi.batchDelete, [['sysDept', 'tree']])
}

export function useImportSysDepts() {
  return useImportMutation('sysDept', sysDeptApi.import)
}
