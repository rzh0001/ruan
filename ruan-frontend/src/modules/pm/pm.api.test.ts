import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest

import { apiClient } from '@/lib/client'
import { PM_PERMISSIONS, pmCodeLabel, pmCodeOptions, toApiDateTime } from './pm.shared'
import { projectApi } from './project/project.data'
import { taskApi } from './task/task.data'
import { badCaseApi } from './badCase/badCase.data'
import { ROUTE_PERMISSIONS } from '@/components/RoutePermissionGuard'

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    delete: jest.fn(),
  },
}))

const get = apiClient.get as ReturnType<typeof jest.fn>
const post = apiClient.post as ReturnType<typeof jest.fn>
const put = apiClient.put as ReturnType<typeof jest.fn>
const del = apiClient.delete as ReturnType<typeof jest.fn>

const PROJECT_ID = '018cc251-f450-7000-8000-000000000001'
const CHILD_ID = '018cc251-f450-7000-8000-000000000002'

describe('PM API 契约（39 个 PM 后端端点，其中 38 个由前端消费）', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    get.mockResolvedValue({ data: {} } as never)
    post.mockResolvedValue({ data: {} } as never)
    put.mockResolvedValue({ data: {} } as never)
    del.mockResolvedValue({ data: true } as never)
  })

  it('项目 5 个端点：page/detail/create/update/delete 带 version 请求体', async () => {
    await projectApi.page({ keyword: 'PM', pageNum: 2, pageSize: 20 })
    expect(get).toHaveBeenCalledWith('/api/pm/project', {
      params: { keyword: 'PM', pageNum: 2, pageSize: 20 },
    })
    await projectApi.detail(PROJECT_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}`)
    await projectApi.create({ key: 'PM', name: '项目' })
    expect(post).toHaveBeenCalledWith('/api/pm/project', { key: 'PM', name: '项目' })
    await projectApi.update(PROJECT_ID, { version: 3, key: 'PM', name: '项目' })
    expect(put).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}`, {
      version: 3, key: 'PM', name: '项目',
    })
    await projectApi.delete(PROJECT_ID, 7)
    expect(del).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}`, { data: { version: 7 } })
  })

  it('项目概览 1 个端点：GET /api/pm/project/{projectId}/overview', async () => {
    await projectApi.overview(PROJECT_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/overview`)
  })

  it('计划 4 个端点与项目计划路径一致', async () => {
    await projectApi.listPlans(PROJECT_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/plans`)
    await projectApi.createPlan(PROJECT_ID, { name: '12月迭代' })
    expect(post).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/plans`, { name: '12月迭代' })
    await projectApi.updatePlan(CHILD_ID, { version: 1, name: 'Q1' })
    expect(put).toHaveBeenCalledWith(`/api/pm/plan/${CHILD_ID}`, { version: 1, name: 'Q1' })
    await projectApi.deletePlan(CHILD_ID, 2)
    expect(del).toHaveBeenCalledWith(`/api/pm/plan/${CHILD_ID}`, { data: { version: 2 } })
  })

  it('成员与申请邀请 8 个端点：无直接加成员接口，删除均带 version', async () => {
    await projectApi.listMembers(PROJECT_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/members`)
    await projectApi.updateMemberRole(PROJECT_ID, CHILD_ID, { version: 1, roleId: CHILD_ID })
    expect(put).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/members/${CHILD_ID}`, {
      version: 1, roleId: CHILD_ID,
    })
    await projectApi.removeMember(PROJECT_ID, CHILD_ID, 4)
    expect(del).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/members/${CHILD_ID}`, {
      data: { version: 4 },
    })
    await projectApi.transferOwner(PROJECT_ID, { version: 5, newOwnerAccountId: CHILD_ID })
    expect(put).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/owner`, {
      version: 5, newOwnerAccountId: CHILD_ID,
    })
    await projectApi.applyJoin(PROJECT_ID, { message: '想参与' })
    expect(post).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/join-requests`, { message: '想参与' })
    await projectApi.invite(PROJECT_ID, {
      accountId: CHILD_ID, targetRoleId: CHILD_ID, expiresAt: '2026-12-31 23:59:59',
    })
    expect(post).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/invites`, {
      accountId: CHILD_ID, targetRoleId: CHILD_ID, expiresAt: '2026-12-31 23:59:59',
    })
    await projectApi.listJoinRequests(PROJECT_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/join-requests`)
    await projectApi.decideJoinRequest(CHILD_ID, { version: 2, status: 'approved' })
    expect(put).toHaveBeenCalledWith(`/api/pm/join-request/${CHILD_ID}/decision`, {
      version: 2, status: 'approved',
    })
  })

  it('状态字典 4 个端点与 V28 项目生效状态口径一致', async () => {
    await projectApi.listStatuses(PROJECT_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/statuses`)
    await projectApi.createStatus(PROJECT_ID, { code: 'custom', name: '自定义', category: 'active' })
    expect(post).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/statuses`, {
      code: 'custom', name: '自定义', category: 'active',
    })
    await projectApi.updateStatus(CHILD_ID, { version: 1, name: '新名称', category: 'done' })
    expect(put).toHaveBeenCalledWith(`/api/pm/task-state/${CHILD_ID}`, {
      version: 1, name: '新名称', category: 'done',
    })
    await projectApi.deleteStatus(CHILD_ID, 3)
    expect(del).toHaveBeenCalledWith(`/api/pm/task-state/${CHILD_ID}`, { data: { version: 3 } })
  })

  it('任务与活动 10 个端点：分页 pageNum/pageSize、评论/上下文/组合动作', async () => {
    await taskApi.page({ projectId: PROJECT_ID, status: 'developing', pageNum: 1, pageSize: 10 })
    expect(get).toHaveBeenCalledWith('/api/pm/task', {
      params: { projectId: PROJECT_ID, status: 'developing', pageNum: 1, pageSize: 10 },
    })
    await taskApi.detail(CHILD_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}`)
    await taskApi.create({ projectId: PROJECT_ID, type: 'task', title: '实现前端' })
    expect(post).toHaveBeenCalledWith('/api/pm/task', {
      projectId: PROJECT_ID, type: 'task', title: '实现前端',
    })
    await taskApi.update(CHILD_ID, { version: 1, title: '标题', type: 'task' })
    expect(put).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}`, {
      version: 1, title: '标题', type: 'task',
    })
    await taskApi.delete(CHILD_ID, 2)
    expect(del).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}`, { data: { version: 2 } })
    await taskApi.context(CHILD_ID)
    expect(get).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}/context`)
    await taskApi.activities(CHILD_ID, { pageNum: 2, pageSize: 20 })
    expect(get).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}/activities`, {
      params: { pageNum: 2, pageSize: 20 },
    })
    await taskApi.comment(CHILD_ID, { note: '评论' })
    expect(post).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}/comments`, { note: '评论' })
    await taskApi.changeStatus(CHILD_ID, { status: 'done', version: 3 })
    expect(put).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}/status`, { status: 'done', version: 3 })
    await taskApi.commentWithStatus(CHILD_ID, { note: '完成', status: 'done', version: 4 })
    expect(post).toHaveBeenCalledWith(`/api/pm/task/${CHILD_ID}/comments-with-status`, {
      note: '完成', status: 'done', version: 4,
    })
  })

  it('附件 2 个端点：multipart 上传与受控下载地址', async () => {
    const file = new File(['hello'], 'evidence.txt', { type: 'text/plain' })
    await taskApi.upload(PROJECT_ID, file, 'task', CHILD_ID)
    expect(post).toHaveBeenCalledWith(
      '/api/pm/upload',
      expect.any(FormData),
      { headers: { 'Content-Type': 'multipart/form-data' } },
    )
    const formData = post.mock.calls[0][1] as FormData
    expect(formData.get('projectId')).toBe(PROJECT_ID)
    expect(formData.get('ownerType')).toBe('task')
    expect(formData.get('ownerId')).toBe(CHILD_ID)
    expect(taskApi.getDownloadUrl(CHILD_ID)).toBe(`/api/pm/attachment/${CHILD_ID}/download`)
  })

  it('Bad Case 4 个端点：检索仅传筛选参数，写操作带 version', async () => {
    await badCaseApi.search({ projectId: PROJECT_ID, source: 'frontend', status: 'checklist' })
    expect(get).toHaveBeenCalledWith('/api/pm/bad-case', {
      params: { projectId: PROJECT_ID, source: 'frontend', status: 'checklist' },
    })
    await badCaseApi.create({ projectId: PROJECT_ID, taskId: CHILD_ID, content: '错误', source: 'frontend' })
    expect(post).toHaveBeenCalledWith('/api/pm/bad-case', {
      projectId: PROJECT_ID, taskId: CHILD_ID, content: '错误', source: 'frontend',
    })
    await badCaseApi.update(CHILD_ID, { version: 1, content: '修正', source: 'backend' })
    expect(put).toHaveBeenCalledWith(`/api/pm/bad-case/${CHILD_ID}`, {
      version: 1, content: '修正', source: 'backend',
    })
    await badCaseApi.delete(CHILD_ID, 6)
    expect(del).toHaveBeenCalledWith(`/api/pm/bad-case/${CHILD_ID}`, { data: { version: 6 } })
  })
})

describe('PM 菜单/权限码与 V1 种子一致性', () => {
  const initSql = readFileSync(
    join(process.cwd(), '..', 'ruan-starter/src/main/resources/db/migration/V1__init_full.sql'),
    'utf8',
  )

  it('前端路由权限规则覆盖 V1 三个 PM 菜单路径与菜单权限码', () => {
    const expected: Record<string, string> = {
      '/pm/project': 'pm:module:access',
      '/pm/task': 'pm:task:read',
      '/pm/bad-case': 'pm:badcase:read',
    }
    Object.entries(expected).forEach(([path, code]) => {
      expect(initSql).toContain(`'${path}'`)
      expect(initSql).toContain(`'${code}'`)
      const rule = ROUTE_PERMISSIONS.find((item) => item.prefix === path)
      expect(rule).toBeDefined()
      expect(rule?.codes).toContain(code)
    })
    // 目录准入码对所有 PM 页面生效（普通 user 角色持有该码与 3 个菜单授权）
    expect(Object.values(expected).every((_, index) =>
      ROUTE_PERMISSIONS.filter((r) => r.prefix.startsWith('/pm/'))[index].codes.includes(PM_PERMISSIONS.MODULE_ACCESS),
    )).toBe(true)
    // 工作区新入口复用模块准入码
    for (const path of ['/pm/inbox', '/pm/my-tasks']) {
      const rule = ROUTE_PERMISSIONS.find((item) => item.prefix === path)
      expect(rule).toBeDefined()
      expect(rule?.codes).toEqual([PM_PERMISSIONS.MODULE_ACCESS])
    }
  })

  it('V1 权限码常量与前端 PM_PERMISSIONS 无遗漏', () => {
    const seededCodes = Array.from(initSql.matchAll(/'pm:[a-z]+:[a-z]+'/g)).map((m) => m[0].slice(1, -1))
    const frontendCodes = Object.values(PM_PERMISSIONS)
    expect(new Set(seededCodes).size).toBeGreaterThanOrEqual(frontendCodes.length)
    frontendCodes.forEach((code) => expect(seededCodes).toContain(code))
  })
})

describe('PM 共享展示工具', () => {
  it('标签映射与选项派生自同一配置', () => {
    expect(pmCodeLabel('badcaseSource', 'frontend')).toBe('前端')
    expect(pmCodeLabel('taskType', 'unknown')).toBe('unknown')
    expect(pmCodeLabel('planStatus', null)).toBe('—')
    expect(pmCodeOptions('stateCategory').map((o) => o.value)).toEqual(['todo', 'active', 'done'])
  })

  it('datetime-local 转换为后端 yyyy-MM-dd HH:mm:ss', () => {
    expect(toApiDateTime('2026-12-24T10:30')).toBe('2026-12-24 10:30:00')
    expect(toApiDateTime('')).toBeUndefined()
  })
})
