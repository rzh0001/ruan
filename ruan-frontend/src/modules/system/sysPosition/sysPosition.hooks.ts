'use client'

import { useQuery } from '@tanstack/react-query'
import { sysPositionApi } from './sysPosition.api'
import type { SysPositionQueryDto, SysPositionCreateDto, SysPositionUpdateDto } from './sysPosition.types'
import { useTableData } from '@/hooks/useTableData'
import { defaultQueryConfig } from '@/utils/query-utils'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysPositionTableData(queryParams: SysPositionQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysPosition', sysPositionApi.getList, queryParams, forceRefreshTrigger)
}

/** 获取单个职位表详情 */
export function useGetSysPosition(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysPosition', id],
    queryFn: () => sysPositionApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysPosition() {
  return useCreateMutation<SysPositionCreateDto>('sysPosition', '职位表', sysPositionApi.create)
}

export function useUpdateSysPosition() {
  return useUpdateMutation<SysPositionUpdateDto>('sysPosition', '职位表', sysPositionApi.update)
}

export function useDeleteSysPosition() {
  return useDeleteMutation('sysPosition', '职位表', sysPositionApi.delete)
}

export function useBatchDeleteSysPositions() {
  return useBatchDeleteMutation('sysPosition', '职位表', sysPositionApi.batchDelete)
}

export function useImportSysPositions() {
  return useImportMutation('sysPosition', sysPositionApi.import)
}
