'use client'

import { roleApi } from './role.api'
import type { RoleQueryDto, RoleCreateDto, RoleUpdateDto } from './role.types'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useRoleTableData(queryParams: RoleQueryDto, forceRefreshTrigger?: number) {
  return useTableData('role', roleApi.getList, queryParams, forceRefreshTrigger)
}

export function useCreateRole() {
  return useCreateMutation<RoleCreateDto>('role', '角色', roleApi.create)
}

export function useUpdateRole() {
  return useUpdateMutation<RoleUpdateDto>('role', '角色', roleApi.update)
}

export function useDeleteRole() {
  return useDeleteMutation('role', '角色', roleApi.delete)
}

export function useBatchDeleteRoles() {
  return useBatchDeleteMutation('role', '角色', roleApi.batchDelete)
}

export function useImportRoles() {
  return useImportMutation('role', roleApi.import)
}
