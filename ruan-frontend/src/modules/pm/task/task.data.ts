'use client'

import { apiClient } from '@/lib/client'
import type { BaseQuery, Page } from '@/types/api'
import { useTableData } from '@/hooks/useTableData'
import { useCreateMutation, useUpdateMutation } from '@/hooks/useCrudMutations'
import { usePmAction, usePmQuery } from '@/modules/pm/pm.hooks'

// ---------------- 视图对象 ----------------

export interface PmProjectBriefVO {
  id: string
  key: string
  name: string
  repoUrl?: string | null
}

export interface PmPlanBriefVO {
  id: string
  projectId: string
  name: string
  goal?: string | null
  startDate?: string | null
  endDate?: string | null
  status: string
  version: number
}

export interface PmTaskVO {
  id: string
  projectId: string
  num: number
  key: string
  type: string
  title: string
  description?: string | null
  status: string
  priority: number
  assigneeId?: string | null
  reporterId?: string | null
  parentId?: string | null
  planId?: string | null
  estimate?: number | null
  created?: string
  updated?: string | null
  version: number
  /** 验收标准总数（列表/写接口聚合，查询失败时可能为 null） */
  standardsTotal?: number | null
  /** 验收标准已通过数 */
  standardsPassed?: number | null
  /** 执行人显示名（昵称优先） */
  assigneeName?: string | null
  /** 报告人显示名（昵称优先） */
  reporterName?: string | null
  /** 状态显示名（项目生效状态字典） */
  statusName?: string | null
  /** 状态显示色（项目生效状态字典） */
  statusColor?: string | null
  /** 状态语义分类：todo|active|done */
  statusCategory?: string | null
}

export interface PmTaskCaseVO {
  id: string
  projectId: string
  standardId: string
  content: string
  status: string
  version: number
}

export interface PmTaskStandardVO {
  id: string
  projectId: string
  taskId: string
  content: string
  status: string
  cases: PmTaskCaseVO[]
  version: number
}

export interface PmTaskDetailVO {
  task: PmTaskVO
  standards: PmTaskStandardVO[]
  project: PmProjectBriefVO
  plan: PmPlanBriefVO | null
}

export interface PmTaskActivityVO {
  id: string
  projectId: string
  taskId: string
  operation: string
  actorId?: string | null
  actorType: string
  body?: string | null
  /** 结构化载荷 JSON 字符串：edit=[{field,from,to}]；attachment={ownerType,ownerId,fileName} */
  metadata?: string | null
  sessionId?: string | null
  model?: string | null
  created?: string
  version: number
  actorName?: string | null
}

export interface PmTaskAttachmentVO {
  id: string
  projectId: string
  fileId: string
  ownerType: string
  ownerId: string
  fileName?: string | null
  mimeType?: string | null
  fileSize?: number | null
  downloadUrl?: string | null
  created?: string
  version: number
}

export interface PmBadCaseBriefVO {
  id: string
  projectId: string
  taskId: string
  content: string
  lesson?: string | null
  source: string
  category?: string | null
  status: string
  version: number
}

export interface PmTaskContextVO extends PmTaskDetailVO {
  activities: PmTaskActivityVO[]
  attachments: PmTaskAttachmentVO[]
  badCases: PmBadCaseBriefVO[]
  checklistBadCases: PmBadCaseBriefVO[]
}

export interface PmUploadVO {
  fileId: string
  fileName?: string
  fileSize?: number
  mimeType?: string
  attachmentId?: string | null
  ownerType?: string | null
  ownerId?: string | null
  downloadUrl?: string | null
}

// ---------------- 请求 DTO ----------------

export interface PmTaskQueryDto extends BaseQuery {
  projectId?: string
  status?: string
  type?: string
  assigneeId?: string
  reporterId?: string
  parentId?: string
  planId?: string
  keyword?: string
  /** 标题关键字（仅匹配标题，不匹配描述） */
  titleKeyword?: string
}

export interface PmTaskCaseItemDto {
  content: string
}

export interface PmTaskStandardItemDto {
  content: string
  cases?: PmTaskCaseItemDto[]
}

export interface PmTaskCreateDto {
  projectId: string
  type: string
  title: string
  status?: string
  description?: string
  priority?: number
  assigneeId?: string
  parentId?: string
  planId?: string
  estimate?: number
  standards?: PmTaskStandardItemDto[]
}

export interface PmTaskUpdateDto {
  version: number
  title: string
  description?: string
  type: string
  priority?: number
  status?: string
  assigneeId?: string
  parentId?: string
  planId?: string
  estimate?: number
}

/** 前端更新入参：id 用于路径，其余字段与后端 PmTaskUpdateDto 一致 */
export type PmTaskUpdateInput = PmTaskUpdateDto & { id: string }

export interface PmTaskStatusUpdateDto {
  status: string
  version: number
  note?: string
  sessionId?: string
  model?: string
}

export interface PmTaskCommentCreateDto {
  note?: string
  attachmentIds?: string[]
  sessionId?: string
  model?: string
}

export interface PmStandardStatusUpdateDto {
  id: string
  status: 'pending' | 'passed' | 'failed'
  version: number
}

export interface PmStandardEvidenceDto {
  standardId: string
  fileId: string
}

export interface PmTaskCommentWithStatusDto {
  note?: string
  attachmentIds?: string[]
  evidence?: PmStandardEvidenceDto[]
  status?: string
  standards?: PmStandardStatusUpdateDto[]
  version?: number
  sessionId?: string
  model?: string
}

export type PmTaskActivityQueryDto = BaseQuery

// ---------------- API（任务/活动 10 端点 + 附件 2 端点） ----------------

export const taskApi = {
  page: (params: PmTaskQueryDto) =>
    apiClient.get<Page<PmTaskVO>>('/api/pm/task', { params }),
  detail: (id: string) => apiClient.get<PmTaskDetailVO>(`/api/pm/task/${id}`),
  create: (data: PmTaskCreateDto) => apiClient.post<PmTaskVO>('/api/pm/task', data),
  update: (id: string, data: PmTaskUpdateDto) =>
    apiClient.put<PmTaskVO>(`/api/pm/task/${id}`, data),
  delete: (id: string, version: number) =>
    apiClient.delete<boolean>(`/api/pm/task/${id}`, { data: { version } }),
  context: (id: string) => apiClient.get<PmTaskContextVO>(`/api/pm/task/${id}/context`),
  activities: (id: string, params: PmTaskActivityQueryDto) =>
    apiClient.get<Page<PmTaskActivityVO>>(`/api/pm/task/${id}/activities`, { params }),
  comment: (id: string, data: PmTaskCommentCreateDto) =>
    apiClient.post<PmTaskActivityVO>(`/api/pm/task/${id}/comments`, data),
  changeStatus: (id: string, data: PmTaskStatusUpdateDto) =>
    apiClient.put<PmTaskVO>(`/api/pm/task/${id}/status`, data),
  commentWithStatus: (id: string, data: PmTaskCommentWithStatusDto) =>
    apiClient.post<PmTaskDetailVO>(`/api/pm/task/${id}/comments-with-status`, data),

  /** PM 内部上传（复用 sys_file，不建「我的文件」；可选挂载 task|standard） */
  upload: (
    projectId: string,
    file: File,
    ownerType?: 'task' | 'standard',
    ownerId?: string,
  ) => {
    const formData = new FormData()
    formData.append('projectId', projectId)
    formData.append('file', file)
    if (ownerType) formData.append('ownerType', ownerType)
    if (ownerId) formData.append('ownerId', ownerId)
    return apiClient.post<PmUploadVO>('/api/pm/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  /** 受控下载地址（禁止暴露 sys_file.url 直链） */
  getDownloadUrl: (attachmentId: string) =>
    `/api/pm/attachment/${attachmentId}/download`,
  /** 带登录态拉取受控附件 Blob（下载端点要求 Bearer token，不能直接用 a[href] 导航） */
  attachmentBlob: async (downloadUrl: string) => {
    const response = await apiClient.get<Blob>(downloadUrl, { responseType: 'blob' })
    return response.data
  },
}

// ---------------- Hooks ----------------

const TASK_KEYS = [
  ['pm', 'task'],
  ['pmTask'],
  ['pm', 'project', 'overview'],
  ['pm', 'project', 'options'],
]

export function useTaskTableData(queryParams: PmTaskQueryDto, forceRefreshTrigger?: number) {
  return useTableData('pmTask', taskApi.page, queryParams, forceRefreshTrigger)
}

export function useCreateTask() {
  return useCreateMutation<PmTaskCreateDto>(
    'pmTask',
    '任务',
    (data) => taskApi.create(data),
    TASK_KEYS,
  )
}

export function useUpdateTask() {
  return useUpdateMutation<PmTaskUpdateInput>(
    'pmTask',
    '任务',
    (data) => taskApi.update(data.id, data),
    TASK_KEYS,
  )
}

export function useDeleteTask() {
  return usePmAction<{ id: string; version: number }, boolean>(
    ({ id, version }) => taskApi.delete(id, version),
    { action: '删除', entity: '任务', invalidate: TASK_KEYS },
  )
}

export function useTaskDetail(taskId?: string | null) {
  return usePmQuery<PmTaskDetailVO>(
    'task',
    'detail',
    taskId,
    () => taskApi.detail(taskId as string),
    Boolean(taskId),
  )
}

export function useTaskContext(taskId?: string | null) {
  return usePmQuery<PmTaskContextVO>(
    'task',
    'context',
    taskId,
    () => taskApi.context(taskId as string),
    Boolean(taskId),
  )
}

export function useTaskActivities(taskId?: string | null, params?: PmTaskActivityQueryDto) {
  return usePmQuery<Page<PmTaskActivityVO>>(
    'task',
    'activities',
    [taskId, params],
    () => taskApi.activities(taskId as string, params ?? {}),
    Boolean(taskId),
  )
}

export function useCreateTaskComment() {
  return usePmAction<{ id: string; data: PmTaskCommentCreateDto }, PmTaskActivityVO>(
    ({ id, data }) => taskApi.comment(id, data),
    {
      action: '发表',
      entity: '评论',
      invalidate: [['pm', 'task', 'detail'], ['pm', 'task', 'context'], ['pm', 'task', 'activities']],
    },
  )
}

export function useChangeTaskStatus() {
  return usePmAction<{ id: string; data: PmTaskStatusUpdateDto }, PmTaskVO>(
    ({ id, data }) => taskApi.changeStatus(id, data),
    {
      action: '更新',
      entity: '任务状态',
      invalidate: [
        ['pmTask'],
        ['pm', 'task'],
        ['pm', 'project', 'statuses'],
        ['pm', 'project', 'overview'],
        ['pm', 'project', 'options'],
      ],
    },
  )
}

export function useCommentWithStatus() {
  return usePmAction<
    { id: string; data: PmTaskCommentWithStatusDto },
    PmTaskDetailVO
  >(
    ({ id, data }) => taskApi.commentWithStatus(id, data),
    {
      action: '提交',
      entity: '评论与验收',
      invalidate: [
        ['pmTask'],
        ['pm', 'task', 'detail'],
        ['pm', 'task', 'context'],
        ['pm', 'task', 'activities'],
      ],
    },
  )
}

export function useUploadPmAttachment() {
  return usePmAction<
    { projectId: string; file: File; ownerType?: 'task' | 'standard'; ownerId?: string },
    PmUploadVO
  >(
    ({ projectId, file, ownerType, ownerId }) =>
      taskApi.upload(projectId, file, ownerType, ownerId),
    {
      action: '上传',
      entity: '附件',
      invalidate: [['pm', 'task', 'context'], ['pm', 'task', 'detail']],
    },
  )
}
