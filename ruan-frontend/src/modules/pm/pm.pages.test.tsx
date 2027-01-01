import { afterEach, beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest

import { useState } from 'react'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import { usePmProjectStore } from '@/stores/pmProject'
import { ProjectPage } from './project/ProjectPage'
import { ProjectBoardView } from './project/ProjectBoardView'
import { ProjectMembersView } from './project/ProjectWorkspaceViews'
import { InviteCandidatePicker } from './project/InviteCandidatePicker'
import { ParentTaskPicker } from './task/ParentTaskPicker'
import { ProjectOverviewView } from './project/ProjectOverviewView'
import { ProjectTasksView } from './project/ProjectTasksView'
import { TaskDetailPage } from './task/TaskDetailPage'
import { BadCasePage } from './badCase/BadCasePage'
import { InboxPage } from './inbox/InboxPage'
import { MyTasksPage } from './task/MyTasksPage'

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

const navigationModule = jest.requireMock<typeof import('next/navigation')>('next/navigation')

const PROJECT_ID = '018cc251-f450-7000-8000-000000000001'
const TASK_ID = '018cc251-f450-7000-8000-000000000002'
const BADCASE_ID = '018cc251-f450-7000-8000-000000000003'
const NOTIFICATION_ID = '018cc251-f450-7000-8000-000000000004'

const project = {
  id: PROJECT_ID,
  key: 'PM',
  name: '项目管理模块',
  description: '演示项目',
  repoUrl: 'https://example.com/repo',
  memberCount: 5,
  taskCount: 3,
  created: '2026-12-24 10:00:00',
  version: 1,
}

const states = [
  { id: 's1', projectId: null, code: 'backlog', name: '待规划', color: '#8B8C8F', category: 'todo', sortOrder: 1, version: 0 },
  { id: 's2', projectId: null, code: 'developing', name: '开发中', color: '#06B6D4', category: 'active', sortOrder: 4, version: 0 },
  { id: 's3', projectId: null, code: 'done', name: '已完成', color: '#22C55E', category: 'done', sortOrder: 8, version: 0 },
]

const task = {
  id: TASK_ID,
  projectId: PROJECT_ID,
  num: 1,
  key: 'PM-1',
  type: 'task',
  title: '实现 PM 前端页面',
  status: 'developing',
  priority: 2,
  assigneeId: 'u-9',
  assigneeName: '老八',
  reporterId: 'u-1',
  reporterName: '总助',
  statusName: '开发中',
  statusColor: '#06B6D4',
  statusCategory: 'active',
  standardsTotal: 3,
  standardsPassed: 1,
  created: '2026-12-24 10:00:00',
  updated: '2026-12-24 11:00:00',
  version: 2,
}

const overview = {
  projectId: PROJECT_ID,
  taskTotal: 5,
  inProgress: 2,
  pendingVerify: 1,
  done: 4,
  badCaseOpen: 3,
  statusCounts: [
    { code: 'backlog', name: '待规划', color: '#8B8C8F', category: 'todo', count: 1 },
    { code: 'developing', name: '开发中', color: '#06B6D4', category: 'active', count: 2 },
    { code: 'done', name: '已完成', color: '#22C55E', category: 'done', count: 2 },
  ],
  completedTrend: [
    { date: '2026-12-20', count: 1 },
    { date: '2026-12-21', count: 2 },
    { date: '2026-12-22', count: 0 },
    { date: '2026-12-23', count: 3 },
    { date: '2026-12-24', count: 1 },
    { date: '2026-12-25', count: 0 },
    { date: '2026-12-26', count: 2 },
  ],
}

const badCase = {
  id: BADCASE_ID,
  projectId: PROJECT_ID,
  taskId: TASK_ID,
  content: '分页重复请求',
  lesson: 'Enter 只触发 blur 提交',
  source: 'frontend',
  category: 'implementation',
  status: 'checklist',
  created: '2026-12-24 10:00:00',
  version: 0,
}

const notification = {
  id: NOTIFICATION_ID,
  channel: 'in_app',
  category: 'pm',
  eventType: 'pm.task.status',
  title: '任务状态已变更',
  content: '任务「实现 PM 前端页面」状态更新',
  targetUrl: `/pm/task/${TASK_ID}`,
  readStatus: 0,
  version: 1,
  created: '2026-12-24 11:00:00',
}

function setupApi() {
  get.mockImplementation((url: string) => {
    if (url === '/api/pm/project') {
      return Promise.resolve({ data: { records: [project], totalRow: 1 } })
    }
    if (url === `/api/pm/project/${PROJECT_ID}`) {
      return Promise.resolve({ data: project })
    }
    if (url === `/api/pm/project/${PROJECT_ID}/overview`) {
      return Promise.resolve({ data: overview })
    }
    if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
      return Promise.resolve({ data: states })
    }
    if (url === '/api/pm/task') {
      return Promise.resolve({ data: { records: [task], totalRow: 1 } })
    }
    if (url === '/api/pm/bad-case') {
      return Promise.resolve({ data: [badCase] })
    }
    if (url === '/api/notification') {
      return Promise.resolve({ data: { records: [notification], totalRow: 1 } })
    }
    if (url.endsWith('/plans') || url.endsWith('/members') || url.endsWith('/join-requests')) {
      return Promise.resolve({ data: [] })
    }
    if (url === `/api/pm/task/${TASK_ID}`) {
      return Promise.resolve({ data: { task, standards: [], project, plan: null } })
    }
    if (url === `/api/pm/task/${TASK_ID}/context`) {
      return Promise.resolve({
        data: {
          task,
          standards: [],
          project,
          plan: null,
          activities: [],
          attachments: [],
          badCases: [],
          checklistBadCases: [],
        },
      })
    }
    if (url === `/api/pm/task/${TASK_ID}/activities`) {
      return Promise.resolve({ data: { records: [], totalRow: 0 } })
    }
    if (url === '/api/system/sys-role/list') {
      return Promise.resolve({ data: [] })
    }
    return Promise.resolve({ data: {} })
  })
  post.mockResolvedValue({ data: {} })
  put.mockResolvedValue({ data: {} })
  del.mockResolvedValue({ data: true })
}

function renderPage(ui: React.ReactElement) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>{ui}</QueryClientProvider>,
  )
}

/** 受控的父任务选择器测试外壳：模拟 TaskForm 通过表单字段回写 value */
function ParentTaskPickerHarness({
  onChange,
}: {
  onChange: (parentId: string, task?: unknown) => void
}) {
  const [value, setValue] = useState('')
  return (
    <ParentTaskPicker
      projectId={PROJECT_ID}
      childType="task"
      value={value}
      onChange={(parentId, task) => {
        setValue(parentId)
        onChange(parentId, task)
      }}
    />
  )
}

beforeAll(() => {
  class ResizeObserverStub {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
  ;(globalThis as unknown as { ResizeObserver: unknown }).ResizeObserver = ResizeObserverStub
  Element.prototype.hasPointerCapture = () => false
  Element.prototype.setPointerCapture = () => {}
  Element.prototype.releasePointerCapture = () => {}
})

beforeEach(() => {
  jest.clearAllMocks()
  localStorage.clear()
  usePmProjectStore.setState({ currentProjectId: null })
  useAuthStore.setState({
    user: {
      id: 'u-1',
      loginName: 'admin',
      nickname: '管理员',
      email: 'admin@example.com',
      permissions: [
        'pm:module:access',
        'pm:project:create',
        'pm:project:manage',
        'pm:badcase:read',
      ],
      roles: ['admin'],
      superAdmin: true,
    },
  })
  setupApi()
})

afterEach(() => {
  useAuthStore.setState({ user: null })
  jest.restoreAllMocks()
})

describe('PM 页面主流程', () => {
  it('全部项目：展示分页与成员/任务统计，创建项目提交到后端，进入工作区跳转概览', async () => {
    const push = jest.fn()
    jest.spyOn(navigationModule, 'useRouter').mockReturnValue({
      push,
      replace: jest.fn(),
      back: jest.fn(),
    } as unknown as ReturnType<typeof navigationModule.useRouter>)

    renderPage(<ProjectPage />)
    expect(screen.getByText('全部项目')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('项目管理模块')).toBeTruthy(), { timeout: 3000 })
    expect(get).toHaveBeenCalledWith('/api/pm/project', {
      params: { pageNum: 1, pageSize: 10 },
    })

    const actionTrigger = document.querySelector('tbody button.h-7.w-7.p-0') as HTMLElement | null
    expect(actionTrigger).toBeTruthy()
    fireEvent.keyDown(actionTrigger as HTMLElement, { key: 'Enter' })
    await waitFor(() => expect(screen.getByText('进入工作区')).toBeTruthy())
    fireEvent.click(screen.getByText('进入工作区'))
    expect(push).toHaveBeenCalledWith(`/pm/project/${PROJECT_ID}/overview`)

    fireEvent.click(screen.getByRole('button', { name: /新增/ }))
    expect(screen.getByText('创建项目')).toBeTruthy()
    fireEvent.change(screen.getByLabelText(/项目 KEY/), { target: { value: 'NEW' } })
    fireEvent.change(screen.getByLabelText(/项目名称/), { target: { value: '新项目' } })
    fireEvent.click(screen.getByRole('button', { name: '创建' }))

    await waitFor(() =>
      expect(post).toHaveBeenCalledWith('/api/pm/project', {
        key: 'NEW',
        name: '新项目',
        description: undefined,
        repoUrl: undefined,
      }),
    )
    jest.restoreAllMocks()
  })

  it('项目表单校验：非法项目 KEY 被拦截且不发 POST', async () => {
    renderPage(<ProjectPage />)
    fireEvent.click(screen.getByRole('button', { name: /新增/ }))
    fireEvent.change(screen.getByLabelText(/项目 KEY/), { target: { value: 'BAD-KEY' } })
    fireEvent.change(screen.getByLabelText(/项目名称/), { target: { value: '测试' } })
    fireEvent.click(screen.getByRole('button', { name: '创建' }))

    await waitFor(() =>
      expect(screen.getByText('项目KEY只能包含字母与数字')).toBeTruthy(),
    )
    expect(post).not.toHaveBeenCalled()
  })

  it('项目概览：请求 overview 接口并展示统计卡片与近期任务', async () => {
    renderPage(<ProjectOverviewView projectId={PROJECT_ID} />)
    await waitFor(() => expect(screen.getByText('项目管理模块')).toBeTruthy(), { timeout: 3000 })
    expect(get).toHaveBeenCalledWith(`/api/pm/project/${PROJECT_ID}/overview`)
    expect(screen.getByText('任务总数')).toBeTruthy()
    expect(screen.getByText('待验收')).toBeTruthy()
    expect(screen.getByText('Bad Cases')).toBeTruthy()
    expect(screen.getByText('3')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy())
  })

  it('项目任务列表：按状态字典分组展示，点击行进入独立详情页，删除按 version 发 DELETE 请求体', async () => {
    const push = jest.fn()
    jest.spyOn(navigationModule, 'useRouter').mockReturnValue({
      push,
      replace: jest.fn(),
      back: jest.fn(),
    } as unknown as ReturnType<typeof navigationModule.useRouter>)

    renderPage(<ProjectTasksView projectId={PROJECT_ID} />)
    expect(screen.getByText('任务列表')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getAllByText('开发中').length).toBeGreaterThan(0)
    expect(screen.getByText('1/3')).toBeTruthy()
    expect(screen.getByTitle('priority 2：高').textContent).toBe('高')
    expect(get).toHaveBeenCalledWith('/api/pm/task', {
      params: { projectId: PROJECT_ID, pageNum: 1, pageSize: 100 },
    })

    fireEvent.click(screen.getByText('实现 PM 前端页面'))
    expect(push).toHaveBeenCalledWith(`/pm/task/${TASK_ID}`)

    fireEvent.click(screen.getByText('删除'))
    await waitFor(() => expect(screen.getByText('确认删除')).toBeTruthy())
    fireEvent.click(screen.getByRole('button', { name: '确定删除' }))
    await waitFor(() =>
      expect(del).toHaveBeenCalledWith(`/api/pm/task/${TASK_ID}`, { data: { version: 2 } }),
    )
  })

  it('项目任务列表：行内改状态携带当前 version 调用状态接口', async () => {
    renderPage(<ProjectTasksView projectId={PROJECT_ID} />)
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
    const trigger = screen.getByRole('button', { name: `修改 PM-1 状态` })
    fireEvent.keyDown(trigger, { key: 'Enter' })
    await waitFor(() =>
      expect(document.querySelectorAll('[role="menuitem"]').length).toBeGreaterThan(0),
    )
    const menuItem = Array.from(document.querySelectorAll('[role="menuitem"]')).find((el) =>
      el.textContent?.includes('已完成'),
    )
    expect(menuItem).toBeTruthy()
    fireEvent.click(menuItem as Element)
    await waitFor(() =>
      expect(put).toHaveBeenCalledWith(`/api/pm/task/${TASK_ID}/status`, {
        status: 'done',
        version: 2,
      }),
    )
  })

  it('Bad Case：展示经验库数据与受控分页，双击弹出只读详情', async () => {
    renderPage(<BadCasePage />)
    expect(screen.getByText('Bad Case')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('分页重复请求')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getByTitle('前端')).toBeTruthy()
    expect(screen.getByTitle('检查项')).toBeTruthy()
    expect(get).toHaveBeenCalledWith('/api/pm/bad-case', {
      params: { projectId: undefined, source: undefined, category: undefined, status: undefined },
    })

    fireEvent.doubleClick(screen.getByText('分页重复请求'))
    await waitFor(() => expect(screen.getByText('Bad Case 详情')).toBeTruthy())
  })

  it('收件箱：按 category=pm 拉取通知，点击未读通知标为已读并跳转 targetUrl', async () => {
    const push = jest.fn()
    jest.spyOn(navigationModule, 'useRouter').mockReturnValue({
      push,
      replace: jest.fn(),
      back: jest.fn(),
    } as unknown as ReturnType<typeof navigationModule.useRouter>)

    renderPage(<InboxPage />)
    expect(screen.getByText('收件箱')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('任务状态已变更')).toBeTruthy(), { timeout: 3000 })
    expect(get).toHaveBeenCalledWith('/api/notification', {
      params: { pageNum: 1, pageSize: 100, category: 'pm' },
    })

    fireEvent.click(screen.getByText('任务状态已变更'))
    await waitFor(() =>
      expect(put).toHaveBeenCalledWith(`/api/notification/${NOTIFICATION_ID}/read`, undefined, {
        params: { version: 1 },
      }),
    )
    expect(push).toHaveBeenCalledWith(`/pm/task/${TASK_ID}`)
    jest.restoreAllMocks()
  })

  it('我的任务：按当前登录账户 assigneeId 跨项目查询并展示任务', async () => {
    renderPage(<MyTasksPage />)
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
    expect(get).toHaveBeenCalledWith('/api/pm/task', {
      params: { assigneeId: 'u-1', pageNum: 1, pageSize: 100 },
    })
    expect(screen.getByText('我的任务')).toBeTruthy()
  })

  it('项目看板：列由状态字典生成、优先级纯文本标签、仅顶栏新建入口，拖拽跨列携带 version 改状态', async () => {
    renderPage(<ProjectBoardView projectId={PROJECT_ID} />)
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getByText('待规划')).toBeTruthy()
    expect(screen.getByText('开发中')).toBeTruthy()
    expect(screen.getByText('已完成')).toBeTruthy()
    expect(screen.getAllByTitle('priority 2：高').length).toBeGreaterThan(0)
    expect(screen.getAllByTitle('priority 2：高')[0].textContent).toBe('高')
    expect(screen.getAllByRole('button', { name: /新建任务/ }).length).toBe(1)

    const dataTransfer = {
      effectAllowed: '',
      dropEffect: '',
      setData: jest.fn(),
      getData: jest.fn(),
    }
    const card = screen.getByText('实现 PM 前端页面').closest('a')
    const doneCol = document.querySelector('[data-status="done"]')
    expect(card).toBeTruthy()
    expect(doneCol).toBeTruthy()
    fireEvent.dragStart(card as Element, { dataTransfer })
    fireEvent.dragOver(doneCol as Element, { dataTransfer })
    fireEvent.drop(doneCol as Element, { dataTransfer })
    await waitFor(() =>
      expect(put).toHaveBeenCalledWith(`/api/pm/task/${TASK_ID}/status`, {
        status: 'done',
        version: 2,
      }),
    )
  })

  it('独立任务详情页：展示属性与任务上下文包，完成并关闭携带 version 调状态接口', async () => {
    renderPage(<TaskDetailPage taskId={TASK_ID} />)
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getAllByTitle('priority 2：高').length).toBeGreaterThan(0)
    expect(screen.getAllByTitle('priority 2：高')[0].textContent).toBe('高')
    expect(screen.getByText('任务上下文包')).toBeTruthy()
    expect(screen.getByText('描述')).toBeTruthy()
    expect(screen.getByText('验收标准')).toBeTruthy()
    expect(screen.getByText('活动流')).toBeTruthy()
    expect(screen.getByText('报告人')).toBeTruthy()
    expect(screen.getByText('总助')).toBeTruthy()
    expect(screen.queryByText('u-1')).toBeNull()

    const doneBtn = screen.getByRole('button', { name: '完成并关闭' }) as HTMLButtonElement
    await waitFor(() => expect(doneBtn.disabled).toBe(false))
    fireEvent.click(doneBtn)
    await waitFor(() =>
      expect(put).toHaveBeenCalledWith(`/api/pm/task/${TASK_ID}/status`, {
        status: 'done',
        version: 2,
      }),
    )
  })

  it('独立任务详情页：非安全上下文无 navigator.clipboard 时回退 execCommand 复制链接', async () => {
    const execCommand = jest.fn((command: string) => command === 'copy')
    ;(document as unknown as { execCommand?: unknown }).execCommand = execCommand
    try {
      renderPage(<TaskDetailPage taskId={TASK_ID} />)
      await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
      fireEvent.click(screen.getByRole('button', { name: '复制任务链接' }))
      await waitFor(() => expect(execCommand).toHaveBeenCalledWith('copy'))
    } finally {
      delete (document as unknown as { execCommand?: unknown }).execCommand
    }
  })

  it('项目看板：任务超过单页上限时显示加载更多并按页追加', async () => {
    const page1 = Array.from({ length: 100 }, (_, index) => ({
      ...task,
      id: `t-${index}`,
      title: `任务 ${index}`,
    }))
    const page2 = [{ ...task, id: 't-100', title: '任务 100' }]
    get.mockImplementation((url: string, config?: { params?: { pageNum?: number } }) => {
      if (url === '/api/pm/task') {
        const pageNum = config?.params?.pageNum ?? 1
        return Promise.resolve({
          data: { records: pageNum === 1 ? page1 : page2, totalRow: 101 },
        })
      }
      if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
        return Promise.resolve({ data: states })
      }
      return Promise.resolve({ data: [] })
    })

    renderPage(<ProjectBoardView projectId={PROJECT_ID} />)
    await waitFor(() => expect(screen.getByText('已显示 100 / 101 条')).toBeTruthy(), {
      timeout: 3000,
    })
    fireEvent.click(screen.getByRole('button', { name: '加载更多' }))
    await waitFor(() => expect(screen.getByText('任务 100')).toBeTruthy())
    expect(screen.queryByRole('button', { name: '加载更多' })).toBeNull()
    expect(get).toHaveBeenCalledWith('/api/pm/task', {
      params: { projectId: PROJECT_ID, pageNum: 2, pageSize: 100 },
    })
  })

  it('独立任务详情页：活动流按时间线渲染，元数据转成中文胶囊而非原始 JSON', async () => {
    const activities = [
      {
        id: 'act-2',
        taskId: TASK_ID,
        projectId: PROJECT_ID,
        operation: 'edit',
        actorId: 'u-1',
        actorType: 'user',
        actorName: '管理员',
        body: '任务状态更新',
        metadata: '[{"field":"status","from":"backlog","to":"developing"}]',
        sessionId: '01a2bf1234567890abcdef',
        model: 'claude-opus-6',
        created: '2026-12-26 21:35:00',
        version: 0,
      },
      {
        id: 'act-1',
        taskId: TASK_ID,
        projectId: PROJECT_ID,
        operation: 'comment',
        actorId: 'u-2',
        actorType: 'user',
        actorName: '老八',
        body: '复测通过',
        metadata: null,
        created: '2026-12-26 21:30:00',
        version: 0,
      },
    ]
    get.mockImplementation((url: string) => {
      if (url === `/api/pm/task/${TASK_ID}/activities`) {
        return Promise.resolve({ data: { records: activities, totalRow: 2 } })
      }
      if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
        return Promise.resolve({ data: states })
      }
      if (url === `/api/pm/task/${TASK_ID}`) {
        return Promise.resolve({ data: { task, standards: [], project, plan: null } })
      }
      if (url === `/api/pm/task/${TASK_ID}/context`) {
        return Promise.resolve({
          data: { task, standards: [], project, plan: null, activities: [], attachments: [], badCases: [], checklistBadCases: [] },
        })
      }
      return Promise.resolve({ data: [] })
    })

    renderPage(<TaskDetailPage taskId={TASK_ID} />)
    await waitFor(() => expect(screen.getByText('复测通过')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getAllByText('老八').length).toBeGreaterThan(0)
    expect(screen.getAllByText('管理员').length).toBeGreaterThan(0)
    expect(screen.getByText('改状态 → 开发中')).toBeTruthy()
    expect(screen.getByText('状态 待规划 → 开发中')).toBeTruthy()
    expect(screen.getByText('当前节点')).toBeTruthy()
    expect(screen.getByText(/session_id: 01a2bf1234567890/)).toBeTruthy()
    expect(screen.queryByText(/\[\{"field"/)).toBeNull()
    const nodes = screen.getAllByText('当前节点')
    expect(nodes.length).toBe(1)
    expect(screen.getByText('复测通过').compareDocumentPosition(screen.getByText('任务状态更新')))
      .toBe(Node.DOCUMENT_POSITION_FOLLOWING)
  })

  it('独立任务详情页：验收标准展示已上传证据，图片证据悬浮预览并点击折叠展开，证据可受控下载', async () => {
    const standardId = 'std-1'
    const evidenceImage = {
      id: 'att-img',
      projectId: PROJECT_ID,
      fileId: 'file-img',
      ownerType: 'standard',
      ownerId: standardId,
      fileName: '截图.png',
      mimeType: 'image/png',
      fileSize: 2048,
      downloadUrl: '/api/pm/attachment/att-img/download',
      version: 0,
    }
    const evidenceLog = {
      id: 'att-log',
      projectId: PROJECT_ID,
      fileId: 'file-log',
      ownerType: 'standard',
      ownerId: standardId,
      fileName: 'smoke.log',
      mimeType: 'text/plain',
      fileSize: 512,
      downloadUrl: '/api/pm/attachment/att-log/download',
      version: 0,
    }
    const standards = [
      {
        id: standardId,
        projectId: PROJECT_ID,
        taskId: TASK_ID,
        content: '接口返回 200',
        status: 'pending',
        cases: [],
        version: 0,
      },
    ]
    const createObjectURL = jest.fn(() => 'blob:preview-1')
    const revokeObjectURL = jest.fn()
    const originalCreateObjectURL = URL.createObjectURL
    const originalRevokeObjectURL = URL.revokeObjectURL
    URL.createObjectURL = createObjectURL
    URL.revokeObjectURL = revokeObjectURL
    const anchorClick = jest.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    try {
      get.mockImplementation((url: string) => {
        if (url === `/api/pm/task/${TASK_ID}`) {
          return Promise.resolve({ data: { task, standards, project, plan: null } })
        }
        if (url === `/api/pm/task/${TASK_ID}/context`) {
          return Promise.resolve({
            data: {
              task,
              standards,
              project,
              plan: null,
              activities: [],
              attachments: [evidenceImage, evidenceLog],
              badCases: [],
              checklistBadCases: [],
            },
          })
        }
        if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
          return Promise.resolve({ data: states })
        }
        if (url === `/api/pm/task/${TASK_ID}/activities`) {
          return Promise.resolve({ data: { records: [], totalRow: 0 } })
        }
        if (url === evidenceImage.downloadUrl || url === evidenceLog.downloadUrl) {
          return Promise.resolve({ data: new Blob(['demo'], { type: 'image/png' }) })
        }
        return Promise.resolve({ data: [] })
      })

      renderPage(<TaskDetailPage taskId={TASK_ID} />)
      await waitFor(() => expect(screen.getByText('截图.png')).toBeTruthy(), { timeout: 3000 })
      expect(screen.getByText('smoke.log')).toBeTruthy()
      expect(screen.getByText('2 KB')).toBeTruthy()
      expect(screen.queryByRole('tooltip')).toBeNull()
      // 非图片证据不提供折叠/展开入口
      expect(screen.queryByRole('button', { name: /预览：smoke\.log/ })).toBeNull()

      const imageToggle = screen.getByRole('button', { name: '展开图片预览：截图.png' })
      expect(imageToggle.getAttribute('aria-expanded')).toBe('false')
      fireEvent.mouseEnter(imageToggle)
      await waitFor(() =>
        expect(get).toHaveBeenCalledWith('/api/pm/attachment/att-img/download', {
          responseType: 'blob',
        }),
      )
      await waitFor(() => expect(screen.getByRole('tooltip')).toBeTruthy())
      expect(createObjectURL).toHaveBeenCalled()
      expect(screen.getByRole('img', { name: '截图.png' })).toBeTruthy()

      fireEvent.mouseLeave(imageToggle)
      await waitFor(() => expect(screen.queryByRole('tooltip')).toBeNull())

      // 点击文件名折叠/展开内联图片预览
      fireEvent.click(imageToggle)
      await waitFor(() =>
        expect(screen.getByRole('region', { name: '图片预览：截图.png' })).toBeTruthy(),
      )
      expect(imageToggle.getAttribute('aria-expanded')).toBe('true')
      expect(screen.getByRole('img', { name: '截图.png' })).toBeTruthy()
      expect(screen.queryByRole('tooltip')).toBeNull()

      // 点击下载按钮不触发展开/折叠状态变化
      fireEvent.click(screen.getByRole('button', { name: '下载证据：截图.png' }))
      await waitFor(() => expect(anchorClick).toHaveBeenCalledTimes(1))
      expect(imageToggle.getAttribute('aria-expanded')).toBe('true')
      expect(screen.getByRole('region', { name: '图片预览：截图.png' })).toBeTruthy()

      fireEvent.click(imageToggle)
      await waitFor(() =>
        expect(screen.queryByRole('region', { name: '图片预览：截图.png' })).toBeNull(),
      )
      expect(imageToggle.getAttribute('aria-expanded')).toBe('false')
      expect(screen.queryByRole('img', { name: '截图.png' })).toBeNull()

      fireEvent.click(screen.getByRole('button', { name: '下载证据：smoke.log' }))
      await waitFor(() =>
        expect(get).toHaveBeenCalledWith('/api/pm/attachment/att-log/download', {
          responseType: 'blob',
        }),
      )
      expect(anchorClick).toHaveBeenCalled()
    } finally {
      anchorClick.mockRestore()
      URL.createObjectURL = originalCreateObjectURL
      URL.revokeObjectURL = originalRevokeObjectURL
    }
  })

  it('独立任务详情页：验收证据上传失败时在证据区持久显示失败原因', async () => {
    const standards = [
      {
        id: 'std-fail',
        projectId: PROJECT_ID,
        taskId: TASK_ID,
        content: '上传凭证可复现',
        status: 'pending',
        cases: [],
        version: 0,
      },
    ]
    get.mockImplementation((url: string) => {
      if (url === `/api/pm/task/${TASK_ID}`) {
        return Promise.resolve({ data: { task, standards, project, plan: null } })
      }
      if (url === `/api/pm/task/${TASK_ID}/context`) {
        return Promise.resolve({
          data: {
            task,
            standards,
            project,
            plan: null,
            activities: [],
            attachments: [],
            badCases: [],
            checklistBadCases: [],
          },
        })
      }
      if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
        return Promise.resolve({ data: states })
      }
      if (url === `/api/pm/task/${TASK_ID}/activities`) {
        return Promise.resolve({ data: { records: [], totalRow: 0 } })
      }
      return Promise.resolve({ data: [] })
    })
    post.mockRejectedValueOnce(new Error('项目不存在或你不是项目成员'))

    const { container } = renderPage(<TaskDetailPage taskId={TASK_ID} />)
    await waitFor(() => expect(screen.getByText('上传凭证可复现')).toBeTruthy(), { timeout: 3000 })
    const fileInput = container.querySelector('input[type="file"]') as HTMLInputElement
    expect(fileInput).toBeTruthy()
    fireEvent.change(fileInput, {
      target: { files: [new File(['proof'], 'proof.png', { type: 'image/png' })] },
    })
    await waitFor(() =>
      expect(screen.getByRole('alert').textContent).toContain(
        '上传失败：项目不存在或你不是项目成员',
      ),
    )
  })

  it('项目成员列表：使用设计稿无竖线表格并展示 accountName', async () => {
    get.mockImplementation((url: string) => {
      if (url === `/api/pm/project/${PROJECT_ID}/members`) {
        return Promise.resolve({
          data: [
            {
              id: 'm-1',
              projectId: PROJECT_ID,
              accountId: 'acc-1',
              roleId: 'role-owner',
              roleCode: 'project_owner',
              joinedAt: '2026-12-20 10:00:00',
              version: 0,
              accountName: 'Admin',
            },
            {
              id: 'm-2',
              projectId: PROJECT_ID,
              accountId: 'acc-2',
              roleId: 'role-member',
              roleCode: 'project_member',
              joinedAt: '2026-12-21 10:00:00',
              version: 0,
              accountName: '老八',
            },
          ],
        })
      }
      if (url === `/api/pm/project/${PROJECT_ID}`) {
        return Promise.resolve({ data: project })
      }
      if (url === '/api/system/sys-role/list') {
        return Promise.resolve({ data: [] })
      }
      return Promise.resolve({ data: [] })
    })

    renderPage(<ProjectMembersView projectId={PROJECT_ID} />)
    await waitFor(() => expect(screen.getByText('老八')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getByText('Admin')).toBeTruthy()
    expect(screen.getByText('owner')).toBeTruthy()
    expect(screen.queryByText('acc-1')).toBeNull()
    expect(screen.queryByText('acc-2')).toBeNull()
    const header = screen.getAllByText('成员').find((el) => el.tagName === 'TH')
    expect(header?.className).not.toContain('border-r')
    expect(header?.className).toContain('text-left')
  })

  it('邀请候选人选择器：按姓名搜索候选人，点选后向上回传账户 ID 且不展示 UUID', async () => {
    const onChange = jest.fn()
    get.mockImplementation((url: string, config?: { params?: { keyword?: string } }) => {
      if (url === `/api/pm/project/${PROJECT_ID}/invite-candidates`) {
        expect(config?.params?.keyword).toBe('张')
        return Promise.resolve({
          data: [{ accountId: 'acc-9', accountName: '张三', loginName: 'zhangsan' }],
        })
      }
      return Promise.resolve({ data: [] })
    })

    renderPage(<InviteCandidatePicker projectId={PROJECT_ID} onChange={onChange} />)
    fireEvent.change(screen.getByLabelText('按姓名或登录名搜索被邀请人'), {
      target: { value: '张' },
    })
    await waitFor(() => expect(screen.getByRole('option', { name: /张三/ })).toBeTruthy(), {
      timeout: 3000,
    })
    fireEvent.click(screen.getByRole('option', { name: /张三/ }))
    expect(onChange).toHaveBeenCalledWith(
      'acc-9',
      expect.objectContaining({ accountId: 'acc-9', accountName: '张三' }),
    )
    expect(screen.getByText('张三')).toBeTruthy()
    expect(screen.queryByText('acc-9')).toBeNull()
  })

  it('父任务选择器：按标题搜索当前项目任务，点选后回传任务 ID 且不展示 UUID', async () => {
    const parentTask = {
      ...task,
      id: '018cc251-f450-7000-8000-000000000009',
      key: 'PM-9',
      type: 'story',
      title: '需求评审与拆解',
    }
    const onChange = jest.fn()
    get.mockImplementation(
      (
        url: string,
        config?: { params?: { titleKeyword?: string; keyword?: string; type?: string; projectId?: string } },
      ) => {
        if (url === '/api/pm/task') {
          expect(config?.params?.titleKeyword).toBe('需求')
          expect(config?.params?.keyword).toBeUndefined()
          expect(config?.params?.projectId).toBe(PROJECT_ID)
          expect(config?.params?.type).toBe('story')
          return Promise.resolve({ data: { records: [parentTask], totalRow: 1 } })
        }
        return Promise.resolve({ data: [] })
      },
    )

    renderPage(<ParentTaskPickerHarness onChange={onChange} />)
    expect(screen.queryByText(/任务 UUID/)).toBeNull()
    fireEvent.change(screen.getByLabelText('按标题搜索父任务'), { target: { value: '需求' } })
    await waitFor(
      () => expect(screen.getByRole('option', { name: /需求评审与拆解/ })).toBeTruthy(),
      { timeout: 3000 },
    )
    fireEvent.click(screen.getByRole('option', { name: /需求评审与拆解/ }))
    expect(onChange).toHaveBeenCalledWith(
      parentTask.id,
      expect.objectContaining({ id: parentTask.id, title: '需求评审与拆解' }),
    )
    expect(screen.getByText('PM-9 · 需求评审与拆解')).toBeTruthy()
    expect(screen.queryByText(parentTask.id)).toBeNull()
  })

  it('父任务选择器：已有父任务时按详情接口解析标题，不展示 UUID', async () => {
    const parentTask = {
      ...task,
      id: '018cc251-f450-7000-8000-000000000009',
      key: 'PM-9',
      type: 'task',
      title: '实现父任务',
    }
    get.mockImplementation((url: string) => {
      if (url === `/api/pm/task/${parentTask.id}`) {
        return Promise.resolve({ data: { task: parentTask, standards: [] } })
      }
      return Promise.resolve({ data: null })
    })

    renderPage(
      <ParentTaskPicker
        projectId={PROJECT_ID}
        childType="subtask"
        value={parentTask.id}
        onChange={jest.fn()}
      />,
    )
    await waitFor(() => expect(screen.getByText('PM-9 · 实现父任务')).toBeTruthy(), {
      timeout: 3000,
    })
    expect(screen.queryByText(parentTask.id)).toBeNull()
  })

  it('父任务选择器：Epic 为顶层任务，不提供父任务选择', () => {
    renderPage(
      <ParentTaskPicker projectId={PROJECT_ID} childType="epic" value="" onChange={jest.fn()} />,
    )
    expect(screen.getByText(/不支持设置父任务/)).toBeTruthy()
    expect(screen.queryByLabelText('按标题搜索父任务')).toBeNull()
  })

  it('独立任务详情页：活动流人员字段按成员姓名展示，不显示账户 UUID', async () => {
    const activities = [
      {
        id: 'act-3',
        taskId: TASK_ID,
        projectId: PROJECT_ID,
        operation: 'edit',
        actorId: 'u-1',
        actorType: 'user',
        actorName: '管理员',
        body: '转派任务',
        metadata:
          '[{"field":"assigneeId","from":"acc-2","to":"acc-1"},{"field":"reporterId","from":"acc-9","to":"acc-1"}]',
        created: '2026-12-26 21:40:00',
        version: 0,
      },
    ]
    get.mockImplementation((url: string) => {
      if (url === `/api/pm/task/${TASK_ID}/activities`) {
        return Promise.resolve({ data: { records: activities, totalRow: 1 } })
      }
      if (url === `/api/pm/project/${PROJECT_ID}/members`) {
        return Promise.resolve({
          data: [
            {
              id: 'm-1',
              projectId: PROJECT_ID,
              accountId: 'acc-1',
              roleId: 'role-owner',
              roleCode: 'project_owner',
              joinedAt: '2026-12-20 10:00:00',
              version: 0,
              accountName: 'Admin',
            },
            {
              id: 'm-2',
              projectId: PROJECT_ID,
              accountId: 'acc-2',
              roleId: 'role-member',
              roleCode: 'project_member',
              joinedAt: '2026-12-21 10:00:00',
              version: 0,
              accountName: '老八',
            },
          ],
        })
      }
      if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
        return Promise.resolve({ data: states })
      }
      if (url === `/api/pm/task/${TASK_ID}`) {
        return Promise.resolve({ data: { task, standards: [], project, plan: null } })
      }
      if (url === `/api/pm/task/${TASK_ID}/context`) {
        return Promise.resolve({
          data: {
            task,
            standards: [],
            project,
            plan: null,
            activities: [],
            attachments: [],
            badCases: [],
            checklistBadCases: [],
          },
        })
      }
      return Promise.resolve({ data: [] })
    })

    renderPage(<TaskDetailPage taskId={TASK_ID} />)
    await waitFor(() => expect(screen.getAllByText('执行人 老八 → Admin').length).toBeGreaterThan(0), {
      timeout: 3000,
    })
    expect(screen.getAllByText('报告人 未知成员 → Admin').length).toBeGreaterThan(0)
    expect(screen.queryByText(/acc-2/)).toBeNull()
    expect(screen.queryByText(/acc-9/)).toBeNull()
  })
})
