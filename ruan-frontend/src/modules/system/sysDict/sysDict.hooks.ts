'use client'

import { useQuery } from '@tanstack/react-query'
import { sysDictApi } from './sysDict.api'
import type { SysDictQueryDto, SysDictCreateDto, SysDictUpdateDto } from './sysDict.types'
import { useTableData } from '@/hooks/useTableData'
import { defaultQueryConfig } from '@/utils/query-utils'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysDictTableData(queryParams: SysDictQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDict', sysDictApi.getList, queryParams, forceRefreshTrigger)
}

/** 获取单个字典表详情 */
export function useGetSysDict(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDict', id],
    queryFn: () => sysDictApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysDict() {
  return useCreateMutation<SysDictCreateDto>('sysDict', '字典表', sysDictApi.create)
}

export function useUpdateSysDict() {
  return useUpdateMutation<SysDictUpdateDto>('sysDict', '字典表', sysDictApi.update)
}

export function useDeleteSysDict() {
  return useDeleteMutation('sysDict', '字典表', sysDictApi.delete)
}

export function useBatchDeleteSysDicts() {
  return useBatchDeleteMutation('sysDict', '字典表', sysDictApi.batchDelete)
}

export function useImportSysDicts() {
  return useImportMutation('sysDict', sysDictApi.import)
}
