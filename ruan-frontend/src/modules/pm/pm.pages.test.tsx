import { afterEach, beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest

import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import { usePmProjectStore } from '@/stores/pmProject'
import { ProjectPage } from './project/ProjectPage'
import { TaskPage } from './task/TaskPage'
import { BadCasePage } from './badCase/BadCasePage'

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
const TASK_ID = '018cc251-f450-7000-8000-000000000002'
const BADCASE_ID = '018cc251-f450-7000-8000-000000000003'

const project = {
  id: PROJECT_ID,
  key: 'PM',
  name: '项目管理模块',
  description: '演示项目',
  repoUrl: 'https://example.com/repo',
  baseBranch: 'master',
  created: '2026-12-24 10:00:00',
  version: 1,
}

const task = {
  id: TASK_ID,
  projectId: PROJECT_ID,
  num: 1,
  key: 'PM-1',
  type: 'task',
  title: '实现 PM 前端页面',
  status: 'developing',
  priority: 3,
  created: '2026-12-24 10:00:00',
  updated: '2026-12-24 11:00:00',
  version: 2,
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

function setupApi() {
  get.mockImplementation((url: string) => {
    if (url === '/api/pm/project') {
      return Promise.resolve({ data: { records: [project], totalRow: 1 } })
    }
    if (url === '/api/pm/task') {
      return Promise.resolve({ data: { records: [task], totalRow: 1 } })
    }
    if (url === '/api/pm/bad-case') {
      return Promise.resolve({ data: [badCase] })
    }
    if (url.endsWith('/statuses')) {
      return Promise.resolve({
        data: [
          { id: 's1', projectId: null, code: 'backlog', name: '待规划', color: '#8B8C8F', category: 'todo', sortOrder: 1, version: 0 },
          { id: 's2', projectId: null, code: 'developing', name: '开发中', color: '#06B6D4', category: 'active', sortOrder: 4, version: 0 },
        ],
      })
    }
    if (url.endsWith('/plans')) {
      return Promise.resolve({ data: [] })
    }
    if (url === `/api/pm/task/${TASK_ID}`) {
      return Promise.resolve({ data: { task, standards: [], project, plan: null } })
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
      permissions: ['pm:module:access', 'pm:project:create', 'pm:project:manage'],
      roles: ['admin'],
      superAdmin: true,
    },
  })
  setupApi()
})

afterEach(() => {
  useAuthStore.setState({ user: null })
})

describe('PM 三个页面主流程', () => {
  it('项目列表：展示分页、调用 /api/pm/project 分页参数，创建项目提交到后端', async () => {
    renderPage(<ProjectPage />)
    expect(screen.getByText('项目列表')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('项目管理模块')).toBeTruthy(), { timeout: 3000 })
    expect(get).toHaveBeenCalledWith('/api/pm/project', {
      params: { pageNum: 1, pageSize: 10 },
    })
    expect(screen.getByLabelText('跳至页码')).toBeTruthy()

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
        baseBranch: undefined,
      }),
    )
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

  it('任务看板：状态名称来自后端状态字典，删除按 version 发 DELETE 请求体', async () => {
    renderPage(<TaskPage />)
    expect(screen.getByText('任务看板')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('实现 PM 前端页面')).toBeTruthy(), { timeout: 3000 })
    await waitFor(() => expect(screen.getByText('开发中')).toBeTruthy())
    expect(get).toHaveBeenCalledWith('/api/pm/task', {
      params: { pageNum: 1, pageSize: 10 },
    })

    const deleteBtn = screen.getByText('删除')
    fireEvent.click(deleteBtn)
    await waitFor(() => expect(screen.getByText('确认删除')).toBeTruthy())
    fireEvent.click(screen.getByRole('button', { name: '确定删除' }))
    await waitFor(() =>
      expect(del).toHaveBeenCalledWith(`/api/pm/task/${TASK_ID}`, { data: { version: 2 } }),
    )
  })

  it('Bad Case 经验库：展示经验库数据与受控分页，双击弹出只读详情', async () => {
    renderPage(<BadCasePage />)
    expect(screen.getByText('Bad Case 经验库')).toBeTruthy()
    await waitFor(() => expect(screen.getByText('分页重复请求')).toBeTruthy(), { timeout: 3000 })
    expect(screen.getByTitle('前端')).toBeTruthy()
    expect(screen.getByTitle('检查项')).toBeTruthy()
    expect(get).toHaveBeenCalledWith('/api/pm/bad-case', {
      params: { projectId: undefined, source: undefined, category: undefined, status: undefined },
    })

    fireEvent.doubleClick(screen.getByText('分页重复请求'))
    await waitFor(() => expect(screen.getByText('Bad Case 详情')).toBeTruthy())
  })

  it('顶栏项目上下文作为任务列表默认筛选，切换项目后重新按新项目查询', async () => {
    const SECOND_PROJECT_ID = '018cc251-f450-7000-8000-000000000099'
    usePmProjectStore.setState({ currentProjectId: PROJECT_ID })

    renderPage(<TaskPage />)

    await waitFor(
      () =>
        expect(get).toHaveBeenCalledWith('/api/pm/task', {
          params: { projectId: PROJECT_ID, pageNum: 1, pageSize: 10 },
        }),
      { timeout: 3000 },
    )

    act(() => {
      usePmProjectStore.setState({ currentProjectId: SECOND_PROJECT_ID })
    })

    await waitFor(
      () =>
        expect(get).toHaveBeenCalledWith('/api/pm/task', {
          params: { projectId: SECOND_PROJECT_ID, pageNum: 1, pageSize: 10 },
        }),
      { timeout: 3000 },
    )
  })

  it('顶栏项目上下文作为 Bad Case 列表默认筛选', async () => {
    usePmProjectStore.setState({ currentProjectId: PROJECT_ID })

    renderPage(<BadCasePage />)

    await waitFor(
      () =>
        expect(get).toHaveBeenCalledWith('/api/pm/bad-case', {
          params: { projectId: PROJECT_ID, source: undefined, category: undefined, status: undefined },
        }),
      { timeout: 3000 },
    )
  })
})
