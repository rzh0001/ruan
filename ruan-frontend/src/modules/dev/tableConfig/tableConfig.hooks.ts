'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { tableConfigApi, columnConfigApi } from './tableConfig.api'
import type { 
  TableConfigQueryDto, 
  TableConfigCreateDto, 
  TableConfigUpdateDto,
  ColumnConfigQueryDto,
  ColumnConfigCreateDto,
  ColumnConfigUpdateDto,
} from './tableConfig.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

// ─── 表配置 Hooks ──────────────────────────────────

export function useTableConfigTableData(queryParams: TableConfigQueryDto) {
  return useQuery({
    queryKey: ['tableConfig', queryParams],
    queryFn: () => tableConfigApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

export function useGetTableConfig(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['tableConfig', id],
    queryFn: () => tableConfigApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export const useCreateTableConfig = () =>
  useCreateMutation<TableConfigCreateDto>('tableConfig', '开发工具表配置', tableConfigApi.create)

export const useUpdateTableConfig = () =>
  useUpdateMutation<TableConfigUpdateDto>('tableConfig', '开发工具表配置', tableConfigApi.update)

export const useDeleteTableConfig = () =>
  useDeleteMutation('tableConfig', '开发工具表配置', tableConfigApi.delete)

export const useBatchDeleteTableConfigs = () =>
  useBatchDeleteMutation('tableConfig', '开发工具表配置', tableConfigApi.batchDelete)

export const useImportTableConfigs = () =>
  useImportMutation('tableConfig', tableConfigApi.import)

// ─── 字段配置 Hooks ────────────────────────────────

export function useColumnConfigTableData(queryParams: ColumnConfigQueryDto) {
  return useQuery({
    queryKey: ['columnConfig', queryParams],
    queryFn: () => columnConfigApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

export const useCreateColumnConfig = () =>
  useCreateMutation<ColumnConfigCreateDto>('columnConfig', '开发工具字段配置', columnConfigApi.create)

export const useUpdateColumnConfig = () =>
  useUpdateMutation<ColumnConfigUpdateDto>('columnConfig', '开发工具字段配置', columnConfigApi.update)

export const useDeleteColumnConfig = () =>
  useDeleteMutation('columnConfig', '开发工具字段配置', columnConfigApi.delete)

export const useBatchDeleteColumnConfigs = () =>
  useBatchDeleteMutation('columnConfig', '开发工具字段配置', columnConfigApi.batchDelete)

export const useImportColumnConfigs = () =>
  useImportMutation('columnConfig', columnConfigApi.import)

// ─── 数据库元数据 Hooks ────────────────────────────

export function useAvailableTables() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['database', 'tables'],
    queryFn: () => tableConfigApi.getAvailableTables(),
    ...defaultQueryConfig,
  })
  
  // API 返回 string[]，映射为 TableSelectOption[]
  const availableTables: Array<{ tableName: string }> = (data?.data || []).map((name: string) => ({ tableName: name }))
  
  return {
    availableTables,
    loading: isLoading,
    error
  }
}

export function useTableColumns(tableName: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['database', 'table-columns', tableName],
    queryFn: () => tableConfigApi.getTableColumns(tableName),
    enabled: options?.enabled !== false && !!tableName,
    ...defaultQueryConfig,
  })
}

export function useGenerateDefaultConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (tableName: string) => tableConfigApi.generateDefaultConfig(tableName),
    onSuccess: (result) => {
      toast.success(`成功为表 "${result.data.tableName}" 生成默认配置`)
      queryClient.invalidateQueries({ queryKey: ['tableConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '生成默认配置失败')
    },
  })
}
