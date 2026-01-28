'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { sysDeptApi } from './sysDept.api'
import type { SysDept, SysDeptQueryDto, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 部门表列表数据管理 - 使用React Query
 */
export function useSysDeptTableData(queryParams: SysDeptQueryDto) {
  return useQuery({
    queryKey: ['sysDept', queryParams],
    queryFn: () => sysDeptApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 部门表树形数据管理
 */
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

/**
 * 获取单个部门表详情
 */
export function useGetSysDept(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDept', id],
    queryFn: () => sysDeptApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建部门表
 */
export function useCreateSysDept() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDeptCreateDto) => sysDeptApi.create(data),
    onSuccess: () => {
      toast.success('创建部门表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDept'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建部门表失败')
    },
  })
}

/**
 * 更新部门表
 */
export function useUpdateSysDept() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDeptUpdateDto) => sysDeptApi.update(data),
    onSuccess: () => {
      toast.success('更新部门表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDept'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新部门表失败')
    },
  })
}

/**
 * 删除部门表
 */
export function useDeleteSysDept() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysDeptApi.delete(id),
    onSuccess: () => {
      toast.success('删除部门表成功')
      queryClient.invalidateQueries({ queryKey: ['sysDept'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除部门表失败')
    },
  })
}

/**
 * 批量删除部门表
 */
export function useBatchDeleteSysDepts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysDeptApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个部门表`)
      queryClient.invalidateQueries({ queryKey: ['sysDept'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入部门表
 */
export function useImportSysDepts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => sysDeptApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['sysDept'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}