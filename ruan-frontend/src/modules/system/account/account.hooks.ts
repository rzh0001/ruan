'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { accountApi } from './account.api'
import type { SysAccount, AccountQueryDto, AccountCreateDto, AccountUpdateDto} from './account.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/modules/commons/utils/query-utils'

/**
 * 账户列表数据管理 - 使用React Query
 */
export function useAccountTableData(queryParams: AccountQueryDto) {
  return useQuery({
    queryKey: ['account', queryParams],
    queryFn: () => accountApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 创建账户
 */
export function useCreateAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: AccountCreateDto) => accountApi.create(data),
    onSuccess: () => {
      toast.success('创建账户成功')
      queryClient.invalidateQueries({ queryKey: ['account'] })
      // 账户变更可能影响部门统计，也刷新部门相关数据
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建账户失败')
    },
  })
}

/**
 * 更新账户
 */
export function useUpdateAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: AccountUpdateDto) => accountApi.update(data),
    onSuccess: () => {
      toast.success('更新账户成功')
      queryClient.invalidateQueries({ queryKey: ['account'] })
      // 账户变更可能影响部门统计，也刷新部门相关数据
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新账户失败')
    },
  })
}

/**
 * 删除账户
 */
export function useDeleteAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => accountApi.delete(id),
    onSuccess: () => {
      toast.success('删除账户成功')
      queryClient.invalidateQueries({ queryKey: ['account'] })
      // 账户删除可能影响部门统计，也刷新部门相关数据
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除账户失败')
    },
  })
}

/**
 * 批量删除账户
 */
export function useBatchDeleteAccounts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => accountApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个账户`)
      queryClient.invalidateQueries({ queryKey: ['account'] })
      // 批量删除账户可能影响部门统计，也刷新部门相关数据
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入账户
 */
export function useImportAccounts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => accountApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['account'] })
      // 导入账户可能影响部门统计，也刷新部门相关数据
      queryClient.invalidateQueries({ queryKey: ['deptTree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
