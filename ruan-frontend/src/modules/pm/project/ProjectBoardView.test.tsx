import { beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest

import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

import { apiClient } from '@/lib/client'
import type { PmTaskVO } from '@/modules/pm/task/task.data'
import { ProjectBoardView } from './ProjectBoardView'
import { UNASSIGNED_GROUP_KEY, UNPLANNED_GROUP_KEY } from './boardGrouping'

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    delete: jest.fn(),
  },
}))

const get = apiClient.get as ReturnType<typeof jest.fn>
const put = apiClient.put as ReturnType<typeof jest.fn>

const PROJECT_ID = '018cc251-f450-7000-8000-000000000001'

const states = [
  { id: 's1', projectId: null, code: 'todo', name: '待办', color: '#8B8C8F', category: 'todo', sortOrder: 1, version: 0 },
  { id: 's2', projectId: null, code: 'developing', name: '开发中', color: '#06B6D4', category: 'active', sortOrder: 4, version: 0 },
  { id: 's3', projectId: null, code: 'done', name: '已完成', color: '#22C55E', category: 'done', sortOrder: 8, version: 0 },
]

const members = [
  { id: 'm1', projectId: PROJECT_ID, accountId: 'acc-a', roleId: 'r1', roleCode: 'project_member', version: 1, accountName: '成员甲' },
  { id: 'm2', projectId: PROJECT_ID, accountId: 'acc-b', roleId: 'r1', roleCode: 'project_member', version: 1, accountName: '成员乙' },
  { id: 'm3', projectId: PROJECT_ID, accountId: 'acc-empty', roleId: 'r1', roleCode: 'project_member', version: 1, accountName: '无任务成员' },
]

const plans = [
  { id: 'plan-1', projectId: PROJECT_ID, name: '迭代计划A', status: 'active', version: 1 },
  { id: 'plan-2', projectId: PROJECT_ID, name: '迭代计划B', status: 'active', version: 1 },
]

function makeTask(partial: Partial<PmTaskVO> & { id: string; key: string; title: string }): PmTaskVO {
  return {
    projectId: PROJECT_ID,
    num: 1,
    type: 'task',
    status: 'todo',
    priority: 3,
    statusName: '待办',
    statusColor: '#8B8C8F',
    statusCategory: 'todo',
    version: 2,
    ...partial,
  }
}

const defaultTasks: PmTaskVO[] = [
  makeTask({
    id: 't1',
    key: 'RUAN-1',
    title: '任务一甲的缺陷',
    type: 'bug',
    priority: 2,
    status: 'developing',
    statusName: '开发中',
    assigneeId: 'acc-a',
    assigneeName: '成员甲',
    planId: 'plan-1',
  }),
  makeTask({
    id: 't2',
    key: 'RUAN-2',
    title: '任务二未分配',
    type: 'task',
    priority: 3,
    status: 'todo',
    assigneeId: null,
    planId: 'plan-2',
  }),
  makeTask({
    id: 't3',
    key: 'RUAN-3',
    title: '任务三无计划',
    type: 'story',
    priority: 1,
    status: 'done',
    statusName: '已完成',
    assigneeId: 'acc-a',
    assigneeName: '成员甲',
    planId: null,
  }),
]

function mockBoardApi(tasks: PmTaskVO[] = defaultTasks, totalRow = tasks.length) {
  get.mockImplementation(
    (url: string, config?: { params?: { pageNum?: number; pageSize?: number } }) => {
    if (url === `/api/pm/project/${PROJECT_ID}`) {
      return Promise.resolve({ data: { id: PROJECT_ID, key: 'RUAN', name: 'Ruan 框架', version: 1 } })
    }
    if (url === `/api/pm/project/${PROJECT_ID}/statuses`) {
      return Promise.resolve({ data: states })
    }
    if (url === `/api/pm/project/${PROJECT_ID}/plans`) {
      return Promise.resolve({ data: plans })
    }
    if (url === `/api/pm/project/${PROJECT_ID}/members`) {
      return Promise.resolve({ data: members })
    }
    if (url === '/api/pm/task') {
      const pageNum = config?.params?.pageNum ?? 1
      const pageSize = config?.params?.pageSize ?? 100
      const records = tasks.slice((pageNum - 1) * pageSize, pageNum * pageSize)
      return Promise.resolve({ data: { records, totalRow } })
    }
    return Promise.resolve({ data: [] })
  })
}

function renderBoard() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <ProjectBoardView projectId={PROJECT_ID} />
    </QueryClientProvider>,
  )
}

async function selectPmOption(ariaLabel: string, optionName: string) {
  const trigger = screen.getByRole('combobox', { name: ariaLabel })
  fireEvent.keyDown(trigger, { key: 'Enter' })
  await waitFor(() => expect(screen.getByRole('listbox')).toBeTruthy())
  fireEvent.click(await screen.findByRole('option', { name: optionName }))
  await waitFor(() => expect(screen.queryByRole('listbox')).toBeNull())
}

function columnOf(groupKey: string): HTMLElement {
  const el = document.querySelector(`[data-group-key="${groupKey}"]`)
  expect(el).toBeTruthy()
  return el as HTMLElement
}

async function toggleDisplayColumn(name: string) {
  if (screen.queryAllByRole('menuitemcheckbox').length === 0) {
    const trigger = screen.getByRole('button', { name: '显示列' })
    fireEvent.keyDown(trigger, { key: 'ArrowDown' })
    await waitFor(() => expect(screen.queryAllByRole('menuitemcheckbox').length).toBeGreaterThan(0))
  }
  fireEvent.click(screen.getByRole('menuitemcheckbox', { name }))
}

async function closeDropdown() {
  if (screen.queryAllByRole('menuitemcheckbox').length > 0) {
    fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' })
    await waitFor(() => expect(screen.queryAllByRole('menuitemcheckbox')).toHaveLength(0))
  }
}

function dragPayload() {
  return {
    effectAllowed: '',
    dropEffect: '',
    setData: jest.fn(),
    getData: jest.fn(),
  }
}

beforeAll(() => {
  if (!Element.prototype.hasPointerCapture) {
    Element.prototype.hasPointerCapture = () => false
  }
  if (!Element.prototype.setPointerCapture) {
    Element.prototype.setPointerCapture = () => {}
  }
  if (!Element.prototype.releasePointerCapture) {
    Element.prototype.releasePointerCapture = () => {}
  }
  if (!Element.prototype.scrollIntoView) {
    Element.prototype.scrollIntoView = () => {}
  }
  if (!global.ResizeObserver) {
    global.ResizeObserver = class {
      observe() {}
      unobserve() {}
      disconnect() {}
    } as unknown as typeof ResizeObserver
  }
})

beforeEach(() => {
  jest.clearAllMocks()
  put.mockResolvedValue({ data: {} })
  mockBoardApi()
})

describe('ProjectBoardView 分组切换', () => {
  it('默认按状态分组：状态字典列、折叠完成列、跨列拖拽改状态保持可用', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())

    expect(screen.getByRole('combobox', { name: '分组方式' }).textContent).toContain('按状态')
    expect(document.querySelector('[data-status="todo"]')).toBeTruthy()
    expect(document.querySelector('[data-status="developing"]')).toBeTruthy()
    expect(document.querySelector('[data-status="done"]')).toBeTruthy()
    expect(screen.queryByTestId('board-drag-disabled-hint')).toBeNull()
    expect(screen.getByText('拖拽卡片跨列改状态 → PUT /api/pm/task/{id}/status')).toBeTruthy()

    const card = screen.getByText('任务一甲的缺陷').closest('a') as HTMLAnchorElement
    expect(card.draggable).toBe(true)
    const dt = dragPayload()
    fireEvent.dragStart(card, { dataTransfer: dt })
    const doneCol = document.querySelector('[data-status="done"]') as HTMLElement
    fireEvent.dragOver(doneCol, { dataTransfer: dt })
    fireEvent.drop(doneCol, { dataTransfer: dt })
    await waitFor(() =>
      expect(put).toHaveBeenCalledWith('/api/pm/task/t1/status', { status: 'done', version: 2 }),
    )

    fireEvent.click(screen.getByRole('button', { name: '折叠完成列' }))
    expect(document.querySelector('[data-status="done"]')).toBeNull()
    fireEvent.click(screen.getByTitle('展开 已完成'))
    expect(document.querySelector('[data-status="done"]')).toBeTruthy()
  })

  it('切换按执行人：展示全部项目成员列与未分配列、空分组可见、聚合正确且禁用拖拽并提示', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())

    await selectPmOption('分组方式', '按执行人')

    expect(screen.getByRole('combobox', { name: '分组方式' }).textContent).toContain('按执行人')
    expect(columnOf('acc-a').textContent).toContain('成员甲')
    expect(within(columnOf('acc-a')).getByText('任务一甲的缺陷')).toBeTruthy()
    expect(within(columnOf('acc-a')).getByText('任务三无计划')).toBeTruthy()
    expect(within(columnOf('acc-b')).getByText('暂无任务')).toBeTruthy()
    expect(within(columnOf('acc-empty')).getByText('暂无任务')).toBeTruthy()
    expect(within(columnOf(UNASSIGNED_GROUP_KEY)).getByText('任务二未分配')).toBeTruthy()
    // 状态字典列不再作为分组列出现
    expect(document.querySelector('[data-status="todo"]')).toBeNull()

    const hint = screen.getByTestId('board-drag-disabled-hint')
    expect(hint.textContent).toContain('已禁用拖拽改状态')
    expect(screen.queryByRole('button', { name: '折叠完成列' })).toBeNull()

    const card = screen.getByText('任务一甲的缺陷').closest('a') as HTMLAnchorElement
    expect(card.draggable).toBe(false)
    const dt = dragPayload()
    fireEvent.dragStart(card, { dataTransfer: dt })
    fireEvent.drop(columnOf('acc-b'), { dataTransfer: dt })
    expect(dt.setData).not.toHaveBeenCalled()
    expect(put).not.toHaveBeenCalled()
  })

  it('切换按计划：按计划与未归属计划聚合，空计划列可见，拖拽禁用提示与切回按状态恢复', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())

    await selectPmOption('分组方式', '按计划')

    expect(within(columnOf('plan-1')).getByText('任务一甲的缺陷')).toBeTruthy()
    expect(within(columnOf('plan-2')).getByText('任务二未分配')).toBeTruthy()
    expect(within(columnOf(UNPLANNED_GROUP_KEY)).getByText('任务三无计划')).toBeTruthy()
    expect(screen.getByTestId('board-drag-disabled-hint').textContent).toContain('按计划')

    await selectPmOption('分组方式', '按状态')
    expect(screen.queryByTestId('board-drag-disabled-hint')).toBeNull()
    const card = screen.getByText('任务一甲的缺陷').closest('a') as HTMLAnchorElement
    expect(card.draggable).toBe(true)
  })

  it('非状态分组下筛选叠加与显示列生效：筛选后空分组保留，显示列按当前分组隐藏', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())
    await selectPmOption('分组方式', '按执行人')

    await selectPmOption('优先级筛选', '高')
    expect(within(columnOf('acc-a')).getByText('任务一甲的缺陷')).toBeTruthy()
    expect(within(columnOf('acc-a')).queryByText('任务三无计划')).toBeNull()
    expect(within(columnOf('acc-a')).getByText('1')).toBeTruthy()

    await selectPmOption('类型筛选', '缺陷')
    expect(within(columnOf('acc-a')).getByText('任务一甲的缺陷')).toBeTruthy()
    await selectPmOption('类型筛选', '用户故事')
    expect(within(columnOf('acc-a')).getByText('暂无任务')).toBeTruthy()
    await selectPmOption('类型筛选', '缺陷')

    await selectPmOption('计划筛选', '迭代计划B')
    expect(within(columnOf('acc-a')).getByText('暂无任务')).toBeTruthy()

    await selectPmOption('优先级筛选', '优先级：全部')
    await selectPmOption('类型筛选', '类型：全部')
    await selectPmOption('计划筛选', '计划：全部')
    expect(within(columnOf(UNASSIGNED_GROUP_KEY)).getByText('任务二未分配')).toBeTruthy()

    // 显示列：隐藏「成员乙」列
    await toggleDisplayColumn('成员乙')
    await waitFor(() => expect(document.querySelector('[data-group-key="acc-b"]')).toBeNull())
    expect(document.querySelector(`[data-group-key="${UNASSIGNED_GROUP_KEY}"]`)).toBeTruthy()
    await closeDropdown()

    // 切回按状态时状态列显隐不受成员列隐藏影响
    await selectPmOption('分组方式', '按状态')
    expect(document.querySelector('[data-status="todo"]')).toBeTruthy()
  })

  it('按计划分组下执行人筛选与计划筛选叠加正常', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())
    await selectPmOption('分组方式', '按计划')

    await selectPmOption('执行人筛选', '成员甲')
    expect(within(columnOf('plan-1')).getByText('任务一甲的缺陷')).toBeTruthy()
    expect(within(columnOf('plan-2')).getByText('暂无任务')).toBeTruthy()

    await selectPmOption('计划筛选', '迭代计划B')
    expect(within(columnOf('plan-1')).getByText('暂无任务')).toBeTruthy()
  })

  it('非状态分组下加载更多继续生效并更新各分组卡片', async () => {
    const page1 = Array.from({ length: 100 }, (_, i) =>
      makeTask({
        id: `t-${i}`,
        key: `RUAN-${i}`,
        title: `批量任务 ${i}`,
        assigneeId: i % 2 === 0 ? 'acc-a' : 'acc-b',
      }),
    )
    const extra = makeTask({
      id: 't-extra',
      key: 'RUAN-100',
      title: '追加的未分配任务',
      assigneeId: null,
    })
    mockBoardApi([...page1, extra], 101)
    renderBoard()
    await waitFor(() => expect(screen.getByText('已显示 100 / 101 条')).toBeTruthy())

    await selectPmOption('分组方式', '按执行人')
    expect(screen.getByText('已显示 100 / 101 条')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: '加载更多' }))

    await waitFor(() =>
      expect(within(columnOf(UNASSIGNED_GROUP_KEY)).getByText('追加的未分配任务')).toBeTruthy(),
    )
    expect(screen.queryByText('已显示 101 / 101 条')).toBeNull()
  })

  it('单列折叠状态按分组隔离，不误触发按状态的折叠完成列按钮', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())
    await selectPmOption('分组方式', '按执行人')

    fireEvent.click(screen.getByRole('button', { name: '折叠 成员乙' }))
    expect(screen.getByTitle('展开 成员乙')).toBeTruthy()

    await selectPmOption('分组方式', '按状态')
    expect(screen.getByRole('button', { name: '折叠完成列' })).toBeTruthy()
    expect(document.querySelector('[data-status="todo"]')).toBeTruthy()
    expect(document.querySelector('[data-status="done"]')).toBeTruthy()

    await selectPmOption('分组方式', '按执行人')
    expect(screen.getByTitle('展开 成员乙')).toBeTruthy()
  })

  it('全部列被隐藏或筛选无结果时给出正常空态', async () => {
    renderBoard()
    await waitFor(() => expect(screen.getByText('任务一甲的缺陷')).toBeTruthy())

    for (const name of ['待办', '开发中', '已完成']) {
      await toggleDisplayColumn(name)
    }
    await closeDropdown()
    await waitFor(() => expect(screen.getByText('暂无可见列')).toBeTruthy())

    // 切到按执行人不受状态列隐藏影响
    await selectPmOption('分组方式', '按执行人')
    expect(screen.queryByText('暂无可见列')).toBeNull()
    expect(screen.getByText('任务一甲的缺陷')).toBeTruthy()

    // 空任务列表时未分配等分组仍显示暂无任务
    mockBoardApi([], 0)
    fireEvent.click(screen.getByRole('button', { name: /刷新/ }))
    await waitFor(() =>
      expect(within(columnOf(UNASSIGNED_GROUP_KEY)).getByText('暂无任务')).toBeTruthy(),
    )
  })
})
