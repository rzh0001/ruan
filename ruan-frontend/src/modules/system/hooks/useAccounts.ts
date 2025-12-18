import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { accountsApi, type SysAccountCreateDto, type SysAccountUpdateDto } from '../api/accounts'
import type { SysAccountQueryDto } from '../types/account'
import { toast } from 'sonner'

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
      toast.success('创建账户成功')
      // 刷新账户列表
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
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
    mutationFn: (data: SysAccountUpdateDto) => accountsApi.update(data),
    onSuccess: (_, variables) => {
      toast.success('更新账户成功')
      // 刷新账户列表和详情
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['account', variables.id] })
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
    mutationFn: (id: number) => accountsApi.delete(id),
    onSuccess: () => {
      toast.success('删除账户成功')
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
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
    mutationFn: (ids: number[]) => accountsApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个账户`)
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

// TODO: 待实现的API方法
// /**
//  * 重置密码
//  */
// export function useResetPassword() {
//   const queryClient = useQueryClient()
//   
//   return useMutation({
//     mutationFn: ({ id, password }: { id: number; password: string }) => 
//       accountsApi.resetPassword(id, password),
//     onSuccess: () => {
//       queryClient.invalidateQueries({ queryKey: ['accounts'] })
//     },
//   })
// }

// /**
//  * 更新账户状态
//  */
// export function useUpdateAccountStatus() {
//   const queryClient = useQueryClient()
//   
//   return useMutation({
//     mutationFn: ({ id, status }: { id: number; status: number }) => 
//       accountsApi.updateStatus(id, status),
//     onSuccess: () => {
//       queryClient.invalidateQueries({ queryKey: ['accounts'] })
//     },
//   })
// }