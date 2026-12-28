import { afterEach, beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { AppSwitcher } from './AppSwitcher'

const mockPush = jest.fn()

jest.mock('next/navigation', () => ({
  useRouter: () => ({ push: mockPush, replace: jest.fn(), back: jest.fn() }),
  useSearchParams: () => ({ get: jest.fn() }),
  usePathname: () => '/pm/project',
  redirect: jest.fn(),
}))

jest.mock('@/app-registry/AppProvider', () => ({
  useCurrentApp: jest.fn(),
}))

import { useCurrentApp } from '@/app-registry/AppProvider'

type MockFn = ReturnType<typeof jest.fn>
const mockUseCurrentApp = useCurrentApp as unknown as MockFn

const apps = [
  {
    id: 'app-admin',
    appCode: 'ruan-admin',
    appName: 'Ruan 管理后台',
    basePath: '/',
    defaultPath: '/dashboard',
  },
  {
    id: 'app-pm',
    appCode: 'pm-workspace',
    appName: '项目管理',
    basePath: '/pm',
    defaultPath: '/pm/project',
  },
]

function renderSwitcher() {
  return render(<AppSwitcher />)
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

beforeEach(() => {
  mockPush.mockReset()
})

afterEach(() => {
  jest.clearAllMocks()
})

describe('AppSwitcher', () => {
  it('只展示应用名与全部启用应用列表，不混入当前项目名', () => {
    mockUseCurrentApp.mockReturnValue({
      apps,
      currentApp: apps[1],
      isLoading: false,
    })

    renderSwitcher()

    expect(screen.getByText('项目管理')).not.toBeNull()
    expect(screen.getByRole('button', { name: '切换应用，当前 项目管理' })).not.toBeNull()
    expect(screen.queryByText(/项目：/)).toBeNull()
  })

  it('切换应用一律跳转目标应用 defaultPath，即使当前用户无该应用权限也不做菜单兜底', async () => {
    mockUseCurrentApp.mockReturnValue({
      apps,
      currentApp: apps[1],
      isLoading: false,
    })

    renderSwitcher()
    const trigger = screen.getByRole('button', { name: '切换应用，当前 项目管理' })
    fireEvent.pointerDown(trigger, { button: 0, ctrlKey: false, pointerId: 1, pointerType: 'mouse' })
    fireEvent.click(await screen.findByText('Ruan 管理后台'))

    await waitFor(() => {
      expect(mockPush).toHaveBeenCalledWith('/dashboard')
    })
    expect(mockPush).toHaveBeenCalledTimes(1)
  })

  it('只有一个启用应用时仅展示应用名，不渲染切换按钮', () => {
    mockUseCurrentApp.mockReturnValue({
      apps: [apps[1]],
      currentApp: apps[1],
      isLoading: false,
    })

    renderSwitcher()

    expect(screen.getByText('项目管理')).not.toBeNull()
    expect(screen.queryByRole('button', { name: /切换应用/ })).toBeNull()
  })
})
