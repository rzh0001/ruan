'use client'

import { useTableData } from '@/hooks/useTableData'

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

  export: (params: JobLogQueryDto) =>
    apiClient.get('/api/job/job-log/export', { params, responseType: 'blob' }),

  count: (params: JobLogQueryDto) =>
    apiClient.get<number>('/api/job/job-log/count', { params }),
}
