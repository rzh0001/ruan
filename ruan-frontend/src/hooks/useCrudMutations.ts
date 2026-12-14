import { useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'

/**
 * CRUD 通用 mutation 工厂
 * 统一处理 toast、query invalidation 等重复逻辑
 */

function invalidateKeys(client: ReturnType<typeof useQueryClient>, key: string, extra?: string[][]) {
  client.invalidateQueries({ queryKey: [key] })
  extra?.forEach((k) => client.invalidateQueries({ queryKey: k }))
}

// ─── 创建 ──────────────────────────────────────────

export function useCreateMutation<TData>(
  queryKey: string,
  entityName: string,
  mutationFn: (data: TData) => Promise<unknown>,
  extraInvalidateKeys?: string[][],
  onSuccessExtra?: () => void,
) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => {
      toast.success(`创建${entityName}成功`)
      invalidateKeys(queryClient, queryKey, extraInvalidateKeys)
      onSuccessExtra?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || `创建${entityName}失败`)
    },
  })
}

// ─── 更新 ──────────────────────────────────────────

export function useUpdateMutation<TData>(
  queryKey: string,
  entityName: string,
  mutationFn: (data: TData) => Promise<unknown>,
  extraInvalidateKeys?: string[][],
  onSuccessExtra?: () => void,
) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => {
      toast.success(`更新${entityName}成功`)
      invalidateKeys(queryClient, queryKey, extraInvalidateKeys)
      onSuccessExtra?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || `更新${entityName}失败`)
    },
  })
}

// ─── 删除 ──────────────────────────────────────────

export function useDeleteMutation(
  queryKey: string,
  entityName: string,
  mutationFn: (id: string) => Promise<unknown>,
  extraInvalidateKeys?: string[][],
  onSuccessExtra?: () => void,
) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => {
      toast.success(`删除${entityName}成功`)
      invalidateKeys(queryClient, queryKey, extraInvalidateKeys)
      onSuccessExtra?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || `删除${entityName}失败`)
    },
  })
}

// ─── 批量删除 ──────────────────────────────────────

export function useBatchDeleteMutation(
  queryKey: string,
  entityName: string,
  mutationFn: (ids: string[]) => Promise<unknown>,
  extraInvalidateKeys?: string[][],
  onSuccessExtra?: () => void,
) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: (_data, variables) => {
      toast.success(`成功删除 ${variables.length} 个${entityName}`)
      invalidateKeys(queryClient, queryKey, extraInvalidateKeys)
      onSuccessExtra?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

// ─── 导入 ──────────────────────────────────────────

export function useImportMutation(
  queryKey: string,
  mutationFn: (file: File) => Promise<unknown>,
  extraInvalidateKeys?: string[][],
  onSuccessExtra?: () => void,
) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: (result: unknown) => {
      const data = (result as { data: { successCount: number; failCount: number } }).data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      invalidateKeys(queryClient, queryKey, extraInvalidateKeys)
      onSuccessExtra?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
