'use client'

import { useState, useCallback } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { sysDeptApi, type SysDeptTreeVO } from './sysDept.api'
import type { SysDept, SysDeptQueryDto, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'
import { toast } from 'sonner'

/**
 * 部门表格数据管理
 */
export function useSysDeptTableData(defaultParams: SysDeptQueryDto) {
  const [params, setParams] = useState(defaultParams)
  
  const query = useQuery({
    queryKey: ['sysDepts', params],
    queryFn: async () => {
      const response = await sysDeptApi.getList(params)
      return response.data
    },
    staleTime: 30 * 1000, // 30秒内不重新请求
  })

  const updateParams = useCallback((newParams: Partial<SysDeptQueryDto>) => {
    setParams(prev => ({ ...prev, ...newParams }))
  }, [])

  return {
    data: query.data?.records || [],
    total: query.data?.totalRow || 0,
    loading: query.isLoading,
    error: query.error,
    params,
    updateParams,
    refetch: query.refetch,
  }
}

/**
 * 获取部门树形结构
 */
export function useDeptTree() {
  return useQuery({
    queryKey: ['deptTree'],
    queryFn: async () => {
      const response = await sysDeptApi.getTree()
      console.log('🌳 Dept tree API response:', response)
      return response.data
    },
    staleTime: 5 * 60 * 1000, // 5分钟内不重新请求
  })
}

/**
 * 获取子部门ID列表
 */
export function useChildDeptIds(deptId: number | null) {
  return useQuery({
    queryKey: ['childDeptIds', deptId],
    queryFn: async () => {
      if (!deptId) return []
      const response = await sysDeptApi.getChildDeptIds(deptId)
      return response.data
    },
    enabled: !!deptId,
  })
}

/**
 * 创建部门
 */
export function useCreateSysDept() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDeptCreateDto) => sysDeptApi.create(data),
    onSuccess: () => {
      toast.success('创建部门成功')
      // 刷新所有相关查询
      queryClient.invalidateQueries({ queryKey: ['sysDepts'] })
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
      queryClient.refetchQueries({ queryKey: ['sysDepts'] })
      queryClient.refetchQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建部门失败')
    },
  })
}

/**
 * 更新部门
 */
export function useUpdateSysDept() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysDeptUpdateDto) => sysDeptApi.update(data),
    onSuccess: () => {
      toast.success('更新部门成功')
      // 刷新所有相关查询
      queryClient.invalidateQueries({ queryKey: ['sysDepts'] })
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
      queryClient.refetchQueries({ queryKey: ['sysDepts'] })
      queryClient.refetchQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新部门失败')
    },
  })
}

/**
 * 删除部门
 */
export function useDeleteSysDept() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => sysDeptApi.delete(id),
    onSuccess: () => {
      toast.success('删除部门成功')
      // 刷新所有相关查询
      queryClient.invalidateQueries({ queryKey: ['sysDepts'] })
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
      queryClient.refetchQueries({ queryKey: ['sysDepts'] })
      queryClient.refetchQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除部门失败')
    },
  })
}

/**
 * 批量删除部门
 */
export function useBatchDeleteSysDepts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => sysDeptApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个部门`)
      queryClient.invalidateQueries({ queryKey: ['sysDepts'] })
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入部门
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
      queryClient.invalidateQueries({ queryKey: ['sysDepts'] })
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
