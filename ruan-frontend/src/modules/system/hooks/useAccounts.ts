import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { accountsApi } from '../api/accounts'
import type { SysAccountQueryDto, SysAccountCreateDto, SysAccountUpdateDto } from '../types/account'

/**
 * 账户列表查询
 */
export function useAccounts(params: SysAccountQueryDto) {
  return useQuery({
    queryKey: ['accounts', params],
    queryFn: () => accountsApi.getList(params),
    staleTime: 5 * 60 * 1000, // 5分钟内数据不过期
  })
}

/**
 * 账户详情查询
 */
export function useAccount(id: number) {
  return useQuery({
    queryKey: ['account', id],
    queryFn: () => accountsApi.getById(id),
    enabled: !!id,
  })
}

/**
 * 创建账户
 */
export function useCreateAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysAccountCreateDto) => accountsApi.create(data),
    onSuccess: () => {
      // 刷新账户列表
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
  })
}

/**
 * 更新账户
 */
export function useUpdateAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: SysAccountUpdateDto) => accountsApi.update(data),
    onSuccess: (_, variables) => {
      // 刷新账户列表和详情
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['account', variables.id] })
    },
  })
}

/**
 * 删除账户
 */
export function useDeleteAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => accountsApi.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
  })
}

/**
 * 批量删除账户
 */
export function useBatchDeleteAccounts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => accountsApi.batchDelete(ids),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
  })
}

/**
 * 重置密码
 */
export function useResetPassword() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: ({ id, password }: { id: number; password: string }) => 
      accountsApi.resetPassword(id, password),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
  })
}

/**
 * 更新账户状态
 */
export function useUpdateAccountStatus() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: ({ id, status }: { id: number; status: number }) => 
      accountsApi.updateStatus(id, status),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
  })
}