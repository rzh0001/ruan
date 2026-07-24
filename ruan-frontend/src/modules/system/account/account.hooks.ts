'use client'

import { accountApi } from './account.api'
import type { AccountQueryDto, AccountCreateDto, AccountUpdateDto } from './account.types'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

const EXTRA_KEYS = [['deptTree']]

export function useAccountTableData(queryParams: AccountQueryDto, forceRefreshTrigger?: number) {
  return useTableData('account', accountApi.getList, queryParams, forceRefreshTrigger)
}

export function useCreateAccount() {
  return useCreateMutation<AccountCreateDto>('account', '账户', accountApi.create, EXTRA_KEYS)
}

export function useUpdateAccount() {
  return useUpdateMutation<AccountUpdateDto>('account', '账户', accountApi.update, EXTRA_KEYS)
}

export function useDeleteAccount() {
  return useDeleteMutation('account', '账户', accountApi.delete, EXTRA_KEYS)
}

export function useBatchDeleteAccounts() {
  return useBatchDeleteMutation('account', '账户', accountApi.batchDelete, EXTRA_KEYS)
}

export function useImportAccounts() {
  return useImportMutation('account', accountApi.import, EXTRA_KEYS)
}
