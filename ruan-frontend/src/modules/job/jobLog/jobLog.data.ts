'use client'

import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useTableData } from '@/hooks/useTableData'
import { toast } from 'sonner'

import { apiClient } from '@/lib/client'
import type { BaseQuery } from '@/types/api'

/** 日志执行状态：0 正常，1 失败。 */
export const JOB_LOG_STATUS = {
  SUCCESS: 0,
  FAILED: 1,
} as const

export type JobLogStatusValue = (typeof JOB_LOG_STATUS)[keyof typeof JOB_LOG_STATUS]

export interface JobLog {
  id: string
  jobName: string
  jobGroup: string
  invokeTarget: string
  jobParams?: string
  jobMessage?: string
  traceId?: string
  status?: JobLogStatusValue
  exceptionInfo?: string
  startTime?: string
  stopTime?: string
  costTime?: number
  created?: string
  updated?: string
}

export interface JobLogQueryDto extends BaseQuery {
  jobName?: string
}

export function useJobLogTableData(queryParams: JobLogQueryDto, forceRefreshTrigger?: number) {
  return useTableData<JobLogQueryDto, { data: { records: JobLog[]; totalRow: number } }>(
    'jobLog',
    jobLogApi.getList,
    queryParams,
    forceRefreshTrigger,
  )
}

export const jobLogApi = {
  getList: (params: JobLogQueryDto) =>
    apiClient.get<{ records: JobLog[]; totalRow: number }>('/api/job/job-log/page', { params }),

  list: (params: JobLogQueryDto) =>
    apiClient.get<JobLog[]>('/api/job/job-log/list', { params }),

  getById: (id: string) =>
    apiClient.get<JobLog>(`/api/job/job-log/${id}`),

  delete: (id: string) =>
    apiClient.delete<boolean>(`/api/job/job-log/${id}`),

  batchDelete: (ids: string[]) =>
    apiClient.delete<boolean>('/api/job/job-log/batch', { data: ids }),

  export: (params: JobLogQueryDto) =>
    apiClient.get('/api/job/job-log/export', { params, responseType: 'blob' }),

  count: (params: JobLogQueryDto) =>
    apiClient.get<number>('/api/job/job-log/count', { params }),
}

/** 清空日志：后端当前无 clear/truncate 接口，使用“先查列表再批量删除”的安全实现。 */
export async function clearJobLogs(): Promise<void> {
  const response = await jobLogApi.list({})
  const ids = (response.data ?? []).map((item) => item.id).filter(Boolean)
  if (ids.length === 0) return
  await jobLogApi.batchDelete(ids)
}

export function useBatchDeleteJobLogs() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (ids: string[]) => jobLogApi.batchDelete(ids),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['jobLog'] })
      toast.success('批量删除任务日志成功')
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除任务日志失败')
    },
  })
}

export function useClearJobLogs() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => clearJobLogs(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['jobLog'] })
      toast.success('任务日志已清空')
    },
    onError: (error: Error) => {
      toast.error(error.message || '清空任务日志失败')
    },
  })
}
