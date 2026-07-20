'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { sysPositionApi } from './sysPosition.api'
import type { SysPositionQueryDto, SysPositionCreateDto, SysPositionUpdateDto } from './sysPosition.types'
import { toast } from 'sonner'
import { useTableData } from '@/hooks/useTableData'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 职位表列表数据管理 - 使用React Query
 * 支持防抖和手动触发刷新
 */
export function useSysPositionTableData(queryParams: SysPositionQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysPosition', sysPositionApi.getList, queryParams, forceRefreshTrigger)
}


/**
 * 获取单个职位表详情
 */
export function useGetSysPosition(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysPosition', id],
    queryFn: () => sysPositionApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建职位表
 */
export function useCreateSysPosition() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysPositionCreateDto) => sysPositionApi.create(data),
    onSuccess: () => {
      toast.success('创建职位表成功')
      queryClient.invalidateQueries({ queryKey: ['sysPosition'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建职位表失败')
    },
  })
}

/**
 * 更新职位表
 */
export function useUpdateSysPosition() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysPositionUpdateDto) => sysPositionApi.update(data),
    onSuccess: () => {
      toast.success('更新职位表成功')
      queryClient.invalidateQueries({ queryKey: ['sysPosition'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新职位表失败')
    },
  })
}

/**
 * 删除职位表
 */
export function useDeleteSysPosition() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysPositionApi.delete(id),
    onSuccess: () => {
      toast.success('删除职位表成功')
      queryClient.invalidateQueries({ queryKey: ['sysPosition'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除职位表失败')
    },
  })
}

/**
 * 批量删除职位表
 */
export function useBatchDeleteSysPositions() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysPositionApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个职位表`)
      queryClient.invalidateQueries({ queryKey: ['sysPosition'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入职位表
 */
export function useImportSysPositions() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => sysPositionApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysPosition'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}