'use client'

import { useQuery } from '@tanstack/react-query'
import { sysDictDataApi } from './sysDictData.api'
import type { SysDictDataQueryDto, SysDictDataCreateDto, SysDictDataUpdateDto } from './sysDictData.types'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysDictDataTableData(queryParams: SysDictDataQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDictData', sysDictDataApi.getList, queryParams, forceRefreshTrigger)
}

/** 字典数据表树形数据管理 */
export function useSysDictDataTree() {
  return useQuery({
    queryKey: ['sysDictData', 'tree'],
    queryFn: async () => {
      const response = await sysDictDataApi.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}

/** 获取单个字典数据表详情 */
export function useGetSysDictData(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDictData', id],
    queryFn: () => sysDictDataApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysDictData() {
  return useCreateMutation<SysDictDataCreateDto>('sysDictData', '字典数据表', sysDictDataApi.create, [['sysDictData', 'tree']])
}

export function useUpdateSysDictData() {
  return useUpdateMutation<SysDictDataUpdateDto>('sysDictData', '字典数据表', sysDictDataApi.update, [['sysDictData', 'tree']])
}

export function useDeleteSysDictData() {
  return useDeleteMutation('sysDictData', '字典数据表', sysDictDataApi.delete, [['sysDictData', 'tree']])
}

export function useBatchDeleteSysDictDatas() {
  return useBatchDeleteMutation('sysDictData', '字典数据表', sysDictDataApi.batchDelete, [['sysDictData', 'tree']])
}

export function useImportSysDictDatas() {
  return useImportMutation('sysDictData', sysDictDataApi.import)
}
