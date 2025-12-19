import { useQuery, useMutation } from '@/modules/commons/hooks/useQuery'
import { accountsApi, type SysAccountCreateDto, type SysAccountUpdateDto } from '../api/accounts'
import type { SysAccountQueryDto } from '../types/account'
import { toast } from 'sonner'

/**
 * 无缓存账户列表查询Hook
 * 每次调用都发送新的API请求
 */
export function useAccountsQuery(params: SysAccountQueryDto) {
  return useQuery(
    (queryParams: SysAccountQueryDto) => {
      console.log('🔄 发送账户列表查询请求:', queryParams)
      return accountsApi.getList(queryParams)
    },
    params
  )
}

/**
 * 无缓存创建账户Hook
 */
export function useCreateAccountMutation() {
  return useMutation((data: SysAccountCreateDto) => {
    console.log('➕ 发送创建账户请求:', data)
    return accountsApi.create(data)
  })
}

/**
 * 无缓存更新账户Hook
 */
export function useUpdateAccountMutation() {
  return useMutation((data: SysAccountUpdateDto) => {
    console.log('✏️ 发送更新账户请求:', data)
    return accountsApi.update(data)
  })
}

/**
 * 无缓存删除账户Hook
 */
export function useDeleteAccountMutation() {
  return useMutation((id: number) => {
    console.log('🗑️ 发送删除账户请求:', id)
    return accountsApi.delete(id)
  })
}

/**
 * 无缓存批量删除账户Hook
 */
export function useBatchDeleteAccountsMutation() {
  return useMutation((ids: number[]) => {
    console.log('🗑️ 发送批量删除账户请求:', ids)
    return accountsApi.batchDelete(ids)
  })
}