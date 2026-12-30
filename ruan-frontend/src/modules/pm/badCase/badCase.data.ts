'use client'

import { apiClient } from '@/lib/client'
import { useQuery } from '@tanstack/react-query'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useCreateMutation, useUpdateMutation } from '@/hooks/useCrudMutations'
import { usePmAction } from '@/modules/pm/pm.hooks'

export interface PmBadCaseVO {
  id: string
  projectId: string
  taskId: string
  activityId?: string | null
  content: string
  lesson?: string | null
  source: string
  category?: string | null
  status: string
  standardId?: string | null
  actorType?: string | null
  created?: string
  updated?: string | null
  version: number
}

export interface PmBadCaseQueryDto {
  projectId?: string
  source?: string
  category?: string
  status?: string
}

export interface PmBadCaseCreateDto {
  projectId: string
  taskId: string
  activityId?: string
  standardId?: string
  content: string
  lesson?: string
  source: string
  category?: string
  status?: string
  actorType?: string
}

export interface PmBadCaseUpdateDto {
  version: number
  content: string
  lesson?: string
  source: string
  category?: string
  status?: string
}

/** 前端更新入参：id 用于路径，其余字段与后端 PmBadCaseUpdateDto 一致 */
export type PmBadCaseUpdateInput = PmBadCaseUpdateDto & { id: string }

export const badCaseApi = {
  /** 检索 Bad Case（后端返回全量列表，项目维度数据权限自动过滤） */
  search: (params: PmBadCaseQueryDto) =>
    apiClient.get<PmBadCaseVO[]>('/api/pm/bad-case', { params }),
  create: (data: PmBadCaseCreateDto) =>
    apiClient.post<PmBadCaseVO>('/api/pm/bad-case', data),
  update: (id: string, data: PmBadCaseUpdateDto) =>
    apiClient.put<PmBadCaseVO>(`/api/pm/bad-case/${id}`, data),
  delete: (id: string, version: number) =>
    apiClient.delete<boolean>(`/api/pm/bad-case/${id}`, { data: { version } }),
}

const BADCASE_KEYS = [['pmBadCase'], ['pm', 'badCase'], ['pm', 'project', 'overview']]

export function useBadCaseList(queryParams: PmBadCaseQueryDto) {
  return useQuery({
    queryKey: ['pmBadCase', 'list', queryParams],
    queryFn: () => badCaseApi.search(queryParams),
    ...defaultQueryConfig,
  })
}

export function useCreateBadCase() {
  return useCreateMutation<PmBadCaseCreateDto>(
    'pmBadCase',
    'Bad Case',
    (data) => badCaseApi.create(data),
    BADCASE_KEYS,
  )
}

export function useUpdateBadCase() {
  return useUpdateMutation<PmBadCaseUpdateInput>(
    'pmBadCase',
    'Bad Case',
    (data) => badCaseApi.update(data.id, data),
    BADCASE_KEYS,
  )
}

export function useDeleteBadCase() {
  return usePmAction<{ id: string; version: number }, boolean>(
    ({ id, version }) => badCaseApi.delete(id, version),
    { action: '删除', entity: 'Bad Case', invalidate: BADCASE_KEYS },
  )
}
