'use client'

import { apiClient } from '@/lib/client'
import type { BaseQuery, Page } from '@/types/api'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
} from '@/hooks/useCrudMutations'
import { usePmAction, usePmQuery } from '@/modules/pm/pm.hooks'
import { PM_PERMISSIONS, pmCodeLabel } from '@/modules/pm/pm.shared'
import { usePermission } from '@/hooks/usePermission'

// ---------------- 项目 ----------------

export interface PmProjectVO {
  id: string
  key: string
  name: string
  description?: string | null
  repoUrl?: string | null
  created?: string
  createdBy?: string | null
  updated?: string | null
  updatedBy?: string | null
  version: number
  /** 项目成员数（列表/详情聚合，缺失时为 null） */
  memberCount?: number | null
  /** 项目任务数（列表/详情聚合，缺失时为 null） */
  taskCount?: number | null
}

// ---------------- 项目概览 ----------------

export interface PmProjectOverviewStatusCount {
  code: string
  name: string
  color?: string | null
  category: string
  count: number
}

export interface PmProjectOverviewTrendPoint {
  date: string
  count: number
}

export interface PmProjectOverviewVO {
  projectId: string
  taskTotal: number
  inProgress: number
  pendingVerify: number
  done: number
  badCaseOpen: number
  statusCounts: PmProjectOverviewStatusCount[]
  completedTrend: PmProjectOverviewTrendPoint[]
}

export interface PmProjectCreateDto {
  key: string
  name: string
  description?: string
  repoUrl?: string
}

export interface PmProjectUpdateDto extends PmProjectCreateDto {
  version: number
}

/** 前端更新入参：id 用于路径，其余字段与后端 PmProjectUpdateDto 一致 */
export type PmProjectUpdateInput = PmProjectUpdateDto & { id: string }

export interface PmProjectQueryDto extends BaseQuery {
  keyword?: string
  projectId?: string
}

export interface VersionReq {
  version: number
}

// ---------------- 计划 ----------------

export interface PmPlanVO {
  id: string
  projectId: string
  name: string
  goal?: string | null
  startDate?: string | null
  endDate?: string | null
  status: string
  created?: string
  version: number
}

export interface PmPlanCreateDto {
  name: string
  goal?: string
  startDate?: string
  endDate?: string
  status?: string
}

export interface PmPlanUpdateDto extends PmPlanCreateDto {
  version: number
}

// ---------------- 成员 / 申请邀请 ----------------

export interface PmProjectMemberVO {
  id: string
  projectId: string
  accountId: string
  roleId: string
  roleCode: string
  joinedAt?: string
  version: number
  accountName?: string | null
}

export interface PmProjectMemberUpdateDto {
  version: number
  roleId: string
}

export interface PmProjectOwnerTransferDto {
  version: number
  newOwnerAccountId: string
}

export interface PmProjectMemberManageVO {
  id: string
  projectId: string
  accountId: string
  type: string
  status: string
  requestedBy?: string | null
  handledBy?: string | null
  handledAt?: string | null
  targetRoleId?: string | null
  expiresAt?: string | null
  message?: string | null
  created?: string
  version: number
  accountName?: string | null
  requestedByName?: string | null
}

export interface PmJoinRequestCreateDto {
  message?: string
}

export interface PmInviteCreateDto {
  accountId: string
  targetRoleId: string
  expiresAt: string
  message?: string
}

export interface PmInviteCandidateVO {
  accountId: string
  accountName?: string | null
  loginName?: string | null
}

export interface PmJoinRequestDecisionDto {
  version: number
  status: 'approved' | 'rejected'
  targetRoleId?: string
}

/** 系统角色 VO（用于取 scope=project 的项目角色选项） */
export interface PmProjectRoleOption {
  id: string
  roleName: string
  roleCode?: string
  status?: number
}

// ---------------- 任务状态字典 ----------------

export interface PmTaskStateVO {
  id: string
  projectId: string | null
  code: string
  name: string
  color?: string | null
  category: string
  sortOrder: number
  version: number
}

export interface PmTaskStateCreateDto {
  code: string
  name: string
  color?: string
  category: string
  sortOrder?: number
}

export interface PmTaskStateUpdateDto extends Omit<PmTaskStateCreateDto, 'code'> {
  version: number
}

// ---------------- API（项目域 21 个端点 + 项目角色选项） ----------------

export const projectApi = {
  // 项目 5
  page: (params: PmProjectQueryDto) =>
    apiClient.get<Page<PmProjectVO>>('/api/pm/project', { params }),
  detail: (id: string) => apiClient.get<PmProjectVO>(`/api/pm/project/${id}`),
  create: (data: PmProjectCreateDto) => apiClient.post<PmProjectVO>('/api/pm/project', data),
  update: (id: string, data: PmProjectUpdateDto) =>
    apiClient.put<PmProjectVO>(`/api/pm/project/${id}`, data),
  delete: (id: string, version: number) =>
    apiClient.delete<boolean>(`/api/pm/project/${id}`, { data: { version } }),
  overview: (projectId: string) =>
    apiClient.get<PmProjectOverviewVO>(`/api/pm/project/${projectId}/overview`),

  // 计划 4
  listPlans: (projectId: string) =>
    apiClient.get<PmPlanVO[]>(`/api/pm/project/${projectId}/plans`),
  createPlan: (projectId: string, data: PmPlanCreateDto) =>
    apiClient.post<PmPlanVO>(`/api/pm/project/${projectId}/plans`, data),
  updatePlan: (id: string, data: PmPlanUpdateDto) =>
    apiClient.put<PmPlanVO>(`/api/pm/plan/${id}`, data),
  deletePlan: (id: string, version: number) =>
    apiClient.delete<boolean>(`/api/pm/plan/${id}`, { data: { version } }),

  // 成员与申请/邀请 9
  listMembers: (projectId: string) =>
    apiClient.get<PmProjectMemberVO[]>(`/api/pm/project/${projectId}/members`),
  updateMemberRole: (projectId: string, memberId: string, data: PmProjectMemberUpdateDto) =>
    apiClient.put<PmProjectMemberVO>(`/api/pm/project/${projectId}/members/${memberId}`, data),
  removeMember: (projectId: string, memberId: string, version: number) =>
    apiClient.delete<boolean>(`/api/pm/project/${projectId}/members/${memberId}`, {
      data: { version },
    }),
  transferOwner: (projectId: string, data: PmProjectOwnerTransferDto) =>
    apiClient.put<PmProjectVO>(`/api/pm/project/${projectId}/owner`, data),
  applyJoin: (projectId: string, data?: PmJoinRequestCreateDto) =>
    apiClient.post<PmProjectMemberManageVO>(`/api/pm/project/${projectId}/join-requests`, data ?? {}),
  invite: (projectId: string, data: PmInviteCreateDto) =>
    apiClient.post<PmProjectMemberManageVO>(`/api/pm/project/${projectId}/invites`, data),
  searchInviteCandidates: (projectId: string, keyword: string) =>
    apiClient.get<PmInviteCandidateVO[]>(`/api/pm/project/${projectId}/invite-candidates`, {
      params: { keyword },
    }),
  listJoinRequests: (projectId: string) =>
    apiClient.get<PmProjectMemberManageVO[]>(`/api/pm/project/${projectId}/join-requests`),
  decideJoinRequest: (id: string, data: PmJoinRequestDecisionDto) =>
    apiClient.put<PmProjectMemberManageVO>(`/api/pm/join-request/${id}/decision`, data),

  // 状态字典 4
  listStatuses: (projectId: string) =>
    apiClient.get<PmTaskStateVO[]>(`/api/pm/project/${projectId}/statuses`),
  createStatus: (projectId: string, data: PmTaskStateCreateDto) =>
    apiClient.post<PmTaskStateVO>(`/api/pm/project/${projectId}/statuses`, data),
  updateStatus: (id: string, data: PmTaskStateUpdateDto) =>
    apiClient.put<PmTaskStateVO>(`/api/pm/task-state/${id}`, data),
  deleteStatus: (id: string, version: number) =>
    apiClient.delete<boolean>(`/api/pm/task-state/${id}`, { data: { version } }),

  /** 项目角色选项（系统角色列表按 scope=project 过滤，仅管理端有权限） */
  listProjectRoles: () =>
    apiClient.get<PmProjectRoleOption[]>('/api/system/sys-role/list', {
      params: { scope: 'project', status: 1 },
    }),
}

// ---------------- Hooks ----------------

const PROJECT_KEYS = [
  ['pm', 'project'],
  ['pm', 'task'],
  ['pm', 'badCase'],
]

export function useProjectTableData(queryParams: PmProjectQueryDto, forceRefreshTrigger?: number) {
  return useTableData('pmProject', projectApi.page, queryParams, forceRefreshTrigger)
}

export function useCreateProject() {
  return useCreateMutation<PmProjectCreateDto>(
    'pmProject',
    '项目',
    (data) => projectApi.create(data),
    PROJECT_KEYS,
  )
}

export function useUpdateProject() {
  return useUpdateMutation<PmProjectUpdateInput>(
    'pmProject',
    '项目',
    (data) => projectApi.update(data.id, data),
    PROJECT_KEYS,
  )
}

export function useDeleteProject() {
  return usePmAction<{ id: string; version: number }, boolean>(
    ({ id, version }) => projectApi.delete(id, version),
    { action: '删除', entity: '项目', invalidate: PROJECT_KEYS },
  )
}

export function useProjectDetail(projectId?: string | null) {
  return usePmQuery<PmProjectVO>(
    'project',
    'detail',
    projectId,
    () => projectApi.detail(projectId as string),
    Boolean(projectId),
  )
}

export function useProjectOverview(projectId?: string | null) {
  return usePmQuery<PmProjectOverviewVO>(
    'project',
    'overview',
    projectId,
    () => projectApi.overview(projectId as string),
    Boolean(projectId),
  )
}

export function useProjectPlans(projectId?: string | null) {
  return usePmQuery<PmPlanVO[]>(
    'project',
    'plans',
    projectId,
    () => projectApi.listPlans(projectId as string),
    Boolean(projectId),
  )
}

export function useProjectMembers(projectId?: string | null) {
  return usePmQuery<PmProjectMemberVO[]>(
    'project',
    'members',
    projectId,
    () => projectApi.listMembers(projectId as string),
    Boolean(projectId),
  )
}

export function useProjectJoinRequests(projectId?: string | null) {
  return usePmQuery<PmProjectMemberManageVO[]>(
    'project',
    'joinRequests',
    projectId,
    () => projectApi.listJoinRequests(projectId as string),
    Boolean(projectId),
  )
}

export function useProjectStatuses(projectId?: string | null) {
  return usePmQuery<PmTaskStateVO[]>(
    'project',
    'statuses',
    projectId,
    () => projectApi.listStatuses(projectId as string),
    Boolean(projectId),
  )
}

export function useProjectRoles() {
  const { hasPermission } = usePermission()
  return usePmQuery<PmProjectRoleOption[]>(
    'project',
    'roles',
    'project-scope',
    () => projectApi.listProjectRoles(),
    hasPermission(PM_PERMISSIONS.PROJECT_MANAGE),
  )
}

/** 可授予的项目角色选项：来自后端 scope=project 角色列表，排除 owner。 */
export function useAssignableProjectRoles() {
  const { data } = useProjectRoles()
  return (data?.data ?? []).filter(
    (role) => role.roleCode !== 'project_owner' && role.status !== 0,
  )
}

export function useCreatePlan() {
  return usePmAction<{ projectId: string; data: PmPlanCreateDto }, PmPlanVO>(
    ({ projectId, data }) => projectApi.createPlan(projectId, data),
    { action: '创建', entity: '计划', invalidate: [['pm', 'project', 'plans']] },
  )
}

export function useUpdatePlan() {
  return usePmAction<{ id: string; data: PmPlanUpdateDto }, PmPlanVO>(
    ({ id, data }) => projectApi.updatePlan(id, data),
    { action: '更新', entity: '计划', invalidate: [['pm', 'project', 'plans']] },
  )
}

export function useDeletePlan() {
  return usePmAction<{ id: string; version: number }, boolean>(
    ({ id, version }) => projectApi.deletePlan(id, version),
    { action: '删除', entity: '计划', invalidate: [['pm', 'project', 'plans'], ['pm', 'task']] },
  )
}

export function useUpdateMemberRole() {
  return usePmAction<
    { projectId: string; memberId: string; data: PmProjectMemberUpdateDto },
    PmProjectMemberVO
  >(
    ({ projectId, memberId, data }) => projectApi.updateMemberRole(projectId, memberId, data),
    { action: '更新', entity: '成员角色', invalidate: [['pm', 'project', 'members']] },
  )
}

export function useRemoveMember() {
  return usePmAction<{ projectId: string; memberId: string; version: number }, boolean>(
    ({ projectId, memberId, version }) => projectApi.removeMember(projectId, memberId, version),
    {
      action: '移除',
      entity: '项目成员',
      invalidate: [
        ['pm', 'project', 'members'],
        ['pm', 'project', 'options'],
        ['pm', 'project', 'detail'],
      ],
    },
  )
}

export function useTransferOwner() {
  return usePmAction<{ projectId: string; data: PmProjectOwnerTransferDto }, PmProjectVO>(
    ({ projectId, data }) => projectApi.transferOwner(projectId, data),
    {
      action: '转让',
      entity: '项目负责人',
      invalidate: [['pm', 'project', 'members'], ['pm', 'project', 'detail'], ['pmProject']],
    },
  )
}

export function useApplyJoin() {
  return usePmAction<{ projectId: string; data?: PmJoinRequestCreateDto }, PmProjectMemberManageVO>(
    ({ projectId, data }) => projectApi.applyJoin(projectId, data),
    { action: '提交', entity: '加入申请', invalidate: [['pm', 'project', 'joinRequests']] },
  )
}

export function useInviteMember() {
  return usePmAction<{ projectId: string; data: PmInviteCreateDto }, PmProjectMemberManageVO>(
    ({ projectId, data }) => projectApi.invite(projectId, data),
    { action: '发送', entity: '加入邀请', invalidate: [['pm', 'project', 'joinRequests']] },
  )
}

export function useDecideJoinRequest() {
  return usePmAction<
    { id: string; data: PmJoinRequestDecisionDto },
    PmProjectMemberManageVO
  >(
    ({ id, data }) => projectApi.decideJoinRequest(id, data),
    {
      action: '处理',
      entity: '加入申请',
      invalidate: [
        ['pm', 'project', 'joinRequests'],
        ['pm', 'project', 'members'],
        ['pm', 'project', 'options'],
        ['pm', 'project', 'detail'],
        ['pmProject'],
      ],
    },
  )
}

export function useCreateProjectStatus() {
  return usePmAction<{ projectId: string; data: PmTaskStateCreateDto }, PmTaskStateVO>(
    ({ projectId, data }) => projectApi.createStatus(projectId, data),
    {
      action: '新增',
      entity: '任务状态',
      invalidate: [['pm', 'project', 'statuses'], ['pm', 'task'], ['pmTask'], ['pm', 'project', 'overview']],
    },
  )
}

export function useUpdateProjectStatus() {
  return usePmAction<{ id: string; data: PmTaskStateUpdateDto }, PmTaskStateVO>(
    ({ id, data }) => projectApi.updateStatus(id, data),
    {
      action: '更新',
      entity: '任务状态',
      invalidate: [['pm', 'project', 'statuses'], ['pm', 'task'], ['pmTask'], ['pm', 'project', 'overview']],
    },
  )
}

export function useDeleteProjectStatus() {
  return usePmAction<{ id: string; version: number }, boolean>(
    ({ id, version }) => projectApi.deleteStatus(id, version),
    {
      action: '删除',
      entity: '任务状态',
      invalidate: [['pm', 'project', 'statuses'], ['pm', 'task'], ['pmTask'], ['pm', 'project', 'overview']],
    },
  )
}

/** 角色展示：优先项目角色名称，未知角色回退到编码中文标签。 */
export function projectRoleLabel(
  roleCode: string,
  roles: PmProjectRoleOption[] = [],
): string {
  const matched = roles.find((r) => r.roleCode === roleCode)
  return matched?.roleName || pmCodeLabel('projectRole', roleCode)
}
