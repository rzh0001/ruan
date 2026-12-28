import { afterEach, beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

import {
  PM_PROJECT_OPTIONS_QUERY_KEY,
  ProjectSwitcher,
  shouldInvalidatePmQueryOnProjectSwitch,
} from './ProjectSwitcher'
import { projectApi } from '@/modules/pm/project/project.data'
import { usePmProjectStore } from '@/stores/pmProject'
import { useAuthStore } from '@/stores/auth'

jest.mock('@/modules/pm/project/project.data', () => ({
  projectApi: {
    page: jest.fn(),
  },
}))

type MockFn = ReturnType<typeof jest.fn>
const mockPage = projectApi.page as unknown as MockFn

const projects = [
  { id: 'p-1', key: 'BOTSMOKE', name: 'Orca Bot 测试联调项目', version: 1 },
  { id: 'p-2', key: 'PM', name: '项目管理平台', version: 1 },
]

function renderSwitcher() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  const view = render(
    <QueryClientProvider client={queryClient}>
      <ProjectSwitcher />
    </QueryClientProvider>,
  )
  return { ...view, queryClient }
}

beforeAll(() => {
  if (!window.PointerEvent) {
    class PointerEventPolyfill extends MouseEvent {
      pointerId: number
      pointerType: string
      constructor(type: string, params: PointerEventInit = {}) {
        super(type, params)
        this.pointerId = params.pointerId ?? 1
        this.pointerType = params.pointerType ?? 'mouse'
      }
    }
    ;(window as unknown as { PointerEvent: unknown }).PointerEvent = PointerEventPolyfill
  }
  Element.prototype.hasPointerCapture = () => false
  Element.prototype.setPointerCapture = () => {}
  Element.prototype.releasePointerCapture = () => {}
  Element.prototype.scrollIntoView = () => {}
})

describe('ProjectSwitcher', () => {
  beforeEach(() => {
    mockPage.mockReset()
    usePmProjectStore.setState({ currentProjectId: null })
    useAuthStore.setState({
      user: {
        id: 'u-1',
        loginName: 'pm-user',
        nickname: 'PM 用户',
        email: 'pm@example.com',
        permissions: ['pm:module:access'],
        roles: ['user'],
      },
    })
    localStorage.clear()
  })

  afterEach(() => {
    jest.clearAllMocks()
  })

  it('默认选中首个项目，下拉来自 PM 项目接口，点击后切换项目上下文', async () => {
    mockPage.mockResolvedValue({
      code: 200,
      message: 'ok',
      data: { records: projects, totalRow: 2 },
    } as never)

    renderSwitcher()

    const trigger = await screen.findByRole('button', { name: '切换项目，当前 BOTSMOKE' })
    expect(trigger.textContent).toContain('项目：BOTSMOKE')
    expect(mockPage).toHaveBeenCalledWith({ pageNum: 1, pageSize: 100 })
    expect(usePmProjectStore.getState().currentProjectId).toBe('p-1')

    fireEvent.pointerDown(trigger, {
      button: 0,
      ctrlKey: false,
      pointerId: 1,
      pointerType: 'mouse',
    })
    fireEvent.click(await screen.findByText('项目管理平台'))

    await waitFor(() => {
      expect(screen.getByRole('button', { name: '切换项目，当前 PM' })).not.toBeNull()
    })
    expect(usePmProjectStore.getState().currentProjectId).toBe('p-2')
  })

  it('持久化的项目已不可见时回退到首个可见项目', async () => {
    usePmProjectStore.setState({ currentProjectId: 'p-deleted' })
    mockPage.mockResolvedValue({
      code: 200,
      message: 'ok',
      data: { records: projects, totalRow: 2 },
    } as never)

    renderSwitcher()

    await screen.findByRole('button', { name: '切换项目，当前 BOTSMOKE' })
    await waitFor(() => {
      expect(usePmProjectStore.getState().currentProjectId).toBe('p-1')
    })
  })

  it('无项目时展示空态且不展示切换下拉', async () => {
    mockPage.mockResolvedValue({
      code: 200,
      message: 'ok',
      data: { records: [], totalRow: 0 },
    } as never)

    renderSwitcher()

    await screen.findByText('项目：暂无可用项目')
    expect(screen.queryByRole('button')).toBeNull()
  })

  it('切换项目仅失效 PM 业务查询，保留项目选项查询', () => {
    expect(shouldInvalidatePmQueryOnProjectSwitch(PM_PROJECT_OPTIONS_QUERY_KEY)).toBe(false)
    expect(shouldInvalidatePmQueryOnProjectSwitch(['pm', 'task', 'list', {}])).toBe(true)
    expect(shouldInvalidatePmQueryOnProjectSwitch(['pmProject', 'list'])).toBe(true)
    expect(shouldInvalidatePmQueryOnProjectSwitch(['pmBadCase', 'list'])).toBe(true)
    expect(shouldInvalidatePmQueryOnProjectSwitch(['apps'])).toBe(false)
  })

  it('无 PM 准入权限时不请求项目列表且不渲染', () => {
    useAuthStore.setState({
      user: {
        id: 'u-2',
        loginName: 'normal-user',
        nickname: '普通用户',
        email: 'user@example.com',
        permissions: [],
        roles: ['user'],
      },
    })

    const { container } = renderSwitcher()

    expect(container.textContent).toBe('')
    expect(mockPage).not.toHaveBeenCalled()
  })
})
