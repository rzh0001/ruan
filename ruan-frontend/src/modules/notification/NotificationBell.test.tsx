import { beforeAll, beforeEach, describe, expect, it } from '@jest/globals'
declare const jest: typeof import('@jest/globals').jest

import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'

import { apiClient } from '@/lib/client'
import { formatNotificationTime, isSafeInternalTargetUrl, NotificationBell } from './NotificationBell'
import type { NotificationVO } from './notification.types'

const mockPush = jest.fn()

jest.mock('next/navigation', () => ({
  useRouter: () => ({ push: mockPush, replace: jest.fn() }),
}))

jest.mock('@/stores/auth', () => ({
  useAuthStore: (selector: (s: { isAuthenticated: boolean }) => unknown) =>
    selector({ isAuthenticated: true }),
}))

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
    put: jest.fn(),
    delete: jest.fn(),
  },
}))

const mockedGet = apiClient.get as unknown as ReturnType<typeof jest.fn>
const mockedPut = apiClient.put as unknown as ReturnType<typeof jest.fn>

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

function sampleItem(overrides: Partial<NotificationVO> = {}): NotificationVO {
  return {
    id: 'noti-1',
    channel: 'in_app',
    category: 'pm',
    eventType: 'pm.task.assigned',
    title: '你被指派了任务 PM-1',
    content: '请尽快处理',
    targetUrl: '/pm/task/1',
    readStatus: 0,
    version: 0,
    created: '2026-12-27 10:00:00',
    ...overrides,
  }
}

function renderBell() {
  const qc = new QueryClient({
    defaultOptions: { queries: { retry: false, gcTime: 0 } },
  })
  const view = render(
    <QueryClientProvider client={qc}>
      <NotificationBell />
    </QueryClientProvider>,
  )
  return { qc, ...view }
}

describe('NotificationBell', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    mockedGet.mockImplementation((url: string) => {
      if (url === '/api/notification/unread-count') {
        return Promise.resolve({ data: 5 })
      }
      return Promise.resolve({
        data: { records: [sampleItem()], totalRow: 1 },
      })
    })
    mockedPut.mockResolvedValue({ data: true })
  })

  it('渲染未读角标并在点击后展开最近通知', async () => {
    renderBell()
    expect((await screen.findByTestId('notification-badge')).textContent).toBe('5')

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })
    expect(Boolean(await screen.findByText('你被指派了任务 PM-1'))).toBe(true)
  })

  it('点击未读通知标记已读并跳转站内 targetUrl', async () => {
    renderBell()
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })
    const itemBtn = await screen.findByText('你被指派了任务 PM-1')
    await act(async () => {
      fireEvent.click(itemBtn)
    })
    await waitFor(() => {
      expect(mockedPut).toHaveBeenCalledWith('/api/notification/noti-1/read', undefined, {
        params: { version: 0 },
      })
    })
    expect(mockPush).toHaveBeenCalledWith('/pm/task/1')
  })

  it('切换 category 过滤并按分类全部已读', async () => {
    renderBell()
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })
    await screen.findByText('你被指派了任务 PM-1')
    await act(async () => {
      fireEvent.click(screen.getByRole('tab', { name: '系统' }))
    })
    await waitFor(() => {
      expect(mockedGet).toHaveBeenCalledWith('/api/notification', {
        params: { pageNum: 1, pageSize: 10, category: 'system' },
      })
    })

    mockedGet.mockImplementation((url: string) => {
      if (url === '/api/notification/unread-count') {
        return Promise.resolve({ data: 2 })
      }
      return Promise.resolve({
        data: {
          records: [sampleItem({ id: 'sys-1', category: 'system', readStatus: 0 })],
          totalRow: 1,
        },
      })
    })
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /全部标记为已读/ }))
    })
    await waitFor(() => {
      expect(mockedPut).toHaveBeenCalledWith('/api/notification/read-all', undefined, {
        params: { category: 'system' },
      })
    })
  })

  it('非站内 targetUrl 不跳转但仍标记已读', async () => {
    mockedGet.mockImplementation((url: string) => {
      if (url === '/api/notification/unread-count') {
        return Promise.resolve({ data: 1 })
      }
      return Promise.resolve({
        data: {
          records: [sampleItem({ targetUrl: 'https://evil.example.com' })],
          totalRow: 1,
        },
      })
    })
    renderBell()
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })
    const title = await screen.findByText('你被指派了任务 PM-1')
    await act(async () => {
      fireEvent.click(title)
    })
    expect(mockPush).not.toHaveBeenCalled()
    expect(mockedPut).toHaveBeenCalledWith('/api/notification/noti-1/read', undefined, {
      params: { version: 0 },
    })
  })

  it('空状态按分类展示主副文案，分类沿用平台口径且无联系我们', async () => {
    mockedGet.mockImplementation((url: string) => {
      if (url === '/api/notification/unread-count') {
        return Promise.resolve({ data: 0 })
      }
      return Promise.resolve({ data: { records: [], totalRow: 0 } })
    })
    renderBell()
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })

    expect(await screen.findByText('消息通知')).toBeTruthy()
    expect(screen.getAllByRole('tab').map((tab) => tab.textContent)).toEqual([
      '全部',
      '系统',
      '项目',
      '安全',
      '文件',
      '任务',
    ])
    expect(await screen.findByText('暂无通知')).toBeTruthy()
    expect(screen.getByText('新的通知会在这里显示')).toBeTruthy()

    await act(async () => {
      fireEvent.click(screen.getByRole('tab', { name: '系统' }))
    })
    expect(await screen.findByText('暂无系统通知')).toBeTruthy()
    expect(screen.getByText('系统相关的通知会在这里显示')).toBeTruthy()
    expect(screen.getByRole('button', { name: /全部标记为已读/ }).hasAttribute('disabled')).toBe(true)
  })

  it('右上角关闭按钮可关闭消息通知面板', async () => {
    renderBell()
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })
    await screen.findByText('消息通知')
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: '关闭消息通知' }))
    })
    await waitFor(() => {
      expect(screen.queryByTestId('notification-panel')).toBeNull()
    })
  })

  it('分类 Tab 满足 ARIA tabs 关联与键盘导航', async () => {
    renderBell()
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /通知中心/ }))
    })
    await screen.findByText('消息通知')

    const tabs = screen.getAllByRole('tab')
    const panel = screen.getByRole('tabpanel')
    expect(tabs.every((tab) => tab.getAttribute('aria-controls') === panel.id)).toBe(true)
    expect(panel.getAttribute('aria-labelledby')).toBe(tabs[0].id)
    expect(tabs.map((tab) => tab.getAttribute('tabindex'))).toEqual([
      '0',
      '-1',
      '-1',
      '-1',
      '-1',
      '-1',
    ])

    await act(async () => {
      fireEvent.keyDown(tabs[0], { key: 'ArrowRight' })
    })
    expect(tabs[1].getAttribute('aria-selected')).toBe('true')
    expect(document.activeElement).toBe(tabs[1])
    expect(panel.getAttribute('aria-labelledby')).toBe(tabs[1].id)
    await waitFor(() => {
      expect(mockedGet).toHaveBeenCalledWith('/api/notification', {
        params: { pageNum: 1, pageSize: 10, category: 'system' },
      })
    })

    await act(async () => {
      fireEvent.keyDown(tabs[1], { key: 'End' })
    })
    expect(tabs[5].getAttribute('aria-selected')).toBe('true')
    expect(document.activeElement).toBe(tabs[5])

    await act(async () => {
      fireEvent.keyDown(tabs[5], { key: 'ArrowRight' })
    })
    expect(tabs[0].getAttribute('aria-selected')).toBe('true')
    expect(document.activeElement).toBe(tabs[0])

    await act(async () => {
      fireEvent.keyDown(tabs[0], { key: 'ArrowLeft' })
    })
    expect(tabs[5].getAttribute('aria-selected')).toBe('true')
    expect(document.activeElement).toBe(tabs[5])

    await act(async () => {
      fireEvent.keyDown(tabs[5], { key: 'Home' })
    })
    expect(tabs[0].getAttribute('aria-selected')).toBe('true')
    expect(document.activeElement).toBe(tabs[0])
  })

  it('工具函数校验安全站内地址与时间格式', () => {
    expect(isSafeInternalTargetUrl('/pm/task/1')).toBe(true)
    expect(isSafeInternalTargetUrl('//evil.com')).toBe(false)
    expect(isSafeInternalTargetUrl('https://evil.com')).toBe(false)
    expect(isSafeInternalTargetUrl('/a\\b')).toBe(false)
    expect(isSafeInternalTargetUrl(null)).toBe(false)
    expect(formatNotificationTime('not-a-date')).toBe('')
    expect(formatNotificationTime(undefined)).toBe('')
    expect(formatNotificationTime('2099-01-01 00:00:00')).toBe('刚刚')
  })
})
