'use client'

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'

/** PM 只读查询：统一查询配置与 query key 前缀。 */
export function usePmQuery<TData>(
  scope: string,
  resource: string,
  params: unknown,
  queryFn: () => Promise<{ data: TData }>,
  enabled = true,
) {
  return useQuery({
    queryKey: ['pm', scope, resource, params],
    queryFn,
    enabled,
    ...defaultQueryConfig,
  })
}

export interface PmActionOptions {
  /** 动作中文名，如「创建」「审批」 */
  action: string
  /** 实体中文名，如「计划」 */
  entity: string
  /** 成功后失效的 query key 前缀 */
  invalidate: string[][]
}

/** PM 写操作：统一后端中文错误提示与关联缓存刷新。 */
export function usePmAction<TInput, TResult>(
  mutationFn: (input: TInput) => Promise<{ data: TResult }>,
  options: PmActionOptions,
) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn,
    onSuccess: () => {
      toast.success(`${options.action}${options.entity}成功`)
      options.invalidate.forEach((key) => {
        void queryClient.invalidateQueries({ queryKey: key })
      })
    },
    onError: (error: Error) => {
      toast.error(error.message || `${options.action}${options.entity}失败`)
    },
  })
}
