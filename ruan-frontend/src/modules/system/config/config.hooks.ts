'use client'

import { configApi } from './config.api'
import type { ConfigQueryDto, ConfigCreateDto, ConfigUpdateDto } from './config.types'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useConfigTableData(queryParams: ConfigQueryDto, forceRefreshTrigger?: number) {
  return useTableData('config', configApi.getList, queryParams, forceRefreshTrigger)
}

export function useCreateConfig() {
  return useCreateMutation<ConfigCreateDto>('config', '系统配置', configApi.create)
}

export function useUpdateConfig() {
  return useUpdateMutation<ConfigUpdateDto>('config', '系统配置', configApi.update)
}

export function useDeleteConfig() {
  return useDeleteMutation('config', '系统配置', configApi.delete)
}

export function useBatchDeleteConfigs() {
  return useBatchDeleteMutation('config', '系统配置', configApi.batchDelete)
}

export function useImportConfigs() {
  return useImportMutation('config', configApi.import)
}
