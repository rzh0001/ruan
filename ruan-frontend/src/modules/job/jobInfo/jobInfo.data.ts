'use client'

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'

import { apiClient } from '@/lib/client'
import type { BaseEntity, BaseQuery, Page } from '@/types/api'
import { useTableData } from '@/hooks/useTableData'
import { defaultQueryConfig } from '@/utils/query-utils'
import {
  useBatchDeleteMutation,
  useCreateMutation,
  useDeleteMutation,
  useUpdateMutation,
} from '@/hooks/useCrudMutations'

/** 任务状态：0 正常，1 暂停。与后端 JobInfo.status 一致。 */
export const JOB_STATUS = {
  NORMAL: 0,
  PAUSED: 1,
} as const

export type JobStatusValue = (typeof JOB_STATUS)[keyof typeof JOB_STATUS]

/** 调度错误策略：1 立即执行，2 执行一次，3 放弃执行。 */
export const MISFIRE_POLICY = {
  FIRE_NOW: 1,
  FIRE_ONCE: 2,
  DO_NOTHING: 3,
} as const

export type MisfirePolicyValue = (typeof MISFIRE_POLICY)[keyof typeof MISFIRE_POLICY]

/** 并发策略：0 允许并发，1 禁止并发。 */
export const JOB_CONCURRENT = {
  ALLOW: 0,
  FORBID: 1,
} as const

export type JobConcurrentValue = (typeof JOB_CONCURRENT)[keyof typeof JOB_CONCURRENT]

export interface JobInfo extends BaseEntity {
  id: string
  jobName: string
  jobGroup: string
  invokeTarget: string
  jobParams?: string
  cronExpression?: string
  misfirePolicy?: MisfirePolicyValue
  concurrent?: JobConcurrentValue
  status?: JobStatusValue
  remark?: string
}

export interface JobInfoCreateDto {
  jobName: string
  jobGroup: string
  invokeTarget: string
  jobParams?: string
  cronExpression?: string
  misfirePolicy?: MisfirePolicyValue
  concurrent?: JobConcurrentValue
  status?: JobStatusValue
  remark?: string
}

export interface JobInfoUpdateDto extends JobInfoCreateDto {
  id: string
}

export interface JobInfoQueryDto extends BaseQuery {
  jobName?: string
}

/**
 * 对 JobInfo 的部分字段更新。
 * 后端 JobInfoUpdateDto 对未提交字段采用“保留原值”合并，因此这里使用 Partial。
 */
export type JobInfoPatchDto = Partial<JobInfoCreateDto> & { id: string }

/**
 * 立即执行调度适配层：调用后端 `POST /api/job/job-info/{id}/run`。
 * 页面不直接依赖具体 URL，后端端点调整时只需修改此处。
 */
export async function runJobNow(id: string): Promise<void> {
  await jobInfoApi.run(id)
}

export const jobInfoApi = {
  getList: (params: JobInfoQueryDto) =>
    apiClient.get<Page<JobInfo>>('/api/job/job-info/page', { params }),

  getById: (id: string) =>
    apiClient.get<JobInfo>(`/api/job/job-info/${id}`),

  list: (params: JobInfoQueryDto) =>
    apiClient.get<JobInfo[]>('/api/job/job-info/list', { params }),

  create: (data: JobInfoCreateDto) =>
    apiClient.post<JobInfo>('/api/job/job-info', data),

  update: (data: JobInfoUpdateDto) =>
    apiClient.put<JobInfo>('/api/job/job-info', data),

  run: (id: string) =>
    apiClient.post<boolean>(`/api/job/job-info/${id}/run`),

  patch: (data: JobInfoPatchDto) =>
    apiClient.put<JobInfo>('/api/job/job-info', data),

  delete: (id: string) =>
    apiClient.delete<boolean>(`/api/job/job-info/${id}`),

  batchDelete: (ids: string[]) =>
    apiClient.delete<boolean>('/api/job/job-info/batch', { data: ids }),

  export: (params: JobInfoQueryDto) =>
    apiClient.get('/api/job/job-info/export', { params, responseType: 'blob' }),

  count: (params: JobInfoQueryDto) =>
    apiClient.get<number>('/api/job/job-info/count', { params }),
}

export function useJobInfoTableData(queryParams: JobInfoQueryDto, forceRefreshTrigger?: number) {
  return useTableData('jobInfo', jobInfoApi.getList, queryParams, forceRefreshTrigger)
}

export function useGetJobInfo(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['jobInfo', id],
    queryFn: () => jobInfoApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateJobInfo() {
  return useCreateMutation<JobInfoCreateDto>('jobInfo', '定时任务', jobInfoApi.create)
}

export function useUpdateJobInfo() {
  return useUpdateMutation<JobInfoUpdateDto>('jobInfo', '定时任务', jobInfoApi.update)
}

export function useDeleteJobInfo() {
  return useDeleteMutation('jobInfo', '定时任务', jobInfoApi.delete)
}

export function useBatchDeleteJobInfos() {
  return useBatchDeleteMutation('jobInfo', '定时任务', jobInfoApi.batchDelete)
}

/** 状态切换 / 暂停 / 恢复：通过现有 PUT 接口局部更新 status。 */
export function useChangeJobStatus() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (variables: { id: string; status: JobStatusValue }) =>
      jobInfoApi.patch({ id: variables.id, status: variables.status }),
    onSuccess: () => {
      toast.success('任务状态更新成功')
      queryClient.invalidateQueries({ queryKey: ['jobInfo'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '任务状态更新失败')
    },
  })
}

/** 立即执行：通过集中适配函数调用后端运行接口。 */
export function useRunJobNow() {
  return useMutation({
    mutationFn: (id: string) => runJobNow(id),
    onError: (error: Error) => {
      toast.error(error.message || '任务执行失败')
    },
  })
}
