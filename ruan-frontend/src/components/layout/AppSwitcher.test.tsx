import { afterEach, beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { toast } from 'sonner'

import { AppSwitcher } from './AppSwitcher'
import { useAuthStore } from '@/stores/auth'
import { sysMenuApi } from '@/modules/system/sysMenu/sysMenu.data'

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

jest.mock('@/modules/system/sysMenu/sysMenu.data', () => ({
  sysMenuApi: {
    getNavigationTree: jest.fn(),
  },
}))

import { useCurrentApp } from '@/app-registry/AppProvider'

type MockFn = ReturnType<typeof jest.fn>
const mockUseCurrentApp = useCurrentApp as unknown as MockFn
const mockGetNavigationTree = sysMenuApi.getNavigationTree as unknown as MockFn
const mockToastError = toast.error as unknown as MockFn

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
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <AppSwitcher />
    </QueryClientProvider>,
  )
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
  mockGetNavigationTree.mockReset()
  mockToastError.mockReset()
  useAuthStore.setState({
    user: {
      id: 'u-1',
      loginName: 'bot_laoba',
      nickname: '老八',
      email: 'bot@example.com',
      permissions: ['system:account:view'],
      roles: ['user'],
    },
  })
})

afterEach(() => {
  jest.clearAllMocks()
})

describe('AppSwitcher', () => {
  it('只展示应用名与可见应用列表，不混入当前项目名', () => {
    mockUseCurrentApp.mockReturnValue({
      apps,
      currentApp: {
        id: 'app-pm',
        appCode: 'pm-workspace',
        appName: '项目管理',
        basePath: '/pm',
        defaultPath: '/pm/project',
      },
      isLoading: false,
    })

    renderSwitcher()

    expect(screen.getByText('项目管理')).not.toBeNull()
    expect(screen.getByRole('button', { name: '切换应用，当前 项目管理' })).not.toBeNull()
    expect(screen.queryByText(/BOTSMOKE/)).toBeNull()
    expect(screen.queryByText(/项目：/)).toBeNull()
  })

  it('defaultPath 无权限时回退到目标应用首个可访问菜单路径', async () => {
    mockUseCurrentApp.mockReturnValue({
      apps,
      currentApp: apps[1],
      isLoading: false,
    })
    mockGetNavigationTree.mockResolvedValue({
      data: [
        { id: 'm1', menuName: '系统管理', isHidden: 0, path: undefined, children: [
          { id: 'm2', menuName: '账户管理', isHidden: 0, path: '/system/account' },
          { id: 'm3', menuName: '角色管理', isHidden: 0, path: '/system/role' },
        ] },
      ],
    })

    renderSwitcher()
    const trigger = screen.getByRole('button', { name: '切换应用，当前 项目管理' })
    fireEvent.pointerDown(trigger, { button: 0, ctrlKey: false, pointerId: 1, pointerType: 'mouse' })
    fireEvent.click(await screen.findByText('Ruan 管理后台'))

    await waitFor(() => {
      expect(mockPush).toHaveBeenCalledWith('/system/account')
    })
    expect(mockGetNavigationTree).toHaveBeenCalledWith('ruan-admin')
    expect(mockToastError).not.toHaveBeenCalled()
  })

  it('目标应用没有任何可访问菜单时不跳转并提示', async () => {
    mockUseCurrentApp.mockReturnValue({
      apps,
      currentApp: apps[1],
      isLoading: false,
    })
    useAuthStore.setState({
      user: {
        id: 'u-2',
        loginName: 'nobody',
        nickname: '无权限用户',
        email: 'nobody@example.com',
        permissions: [],
        roles: ['user'],
      },
    })
    mockGetNavigationTree.mockResolvedValue({
      data: [{ id: 'm2', menuName: '账户管理', isHidden: 0, path: '/system/account' }],
    })

    renderSwitcher()
    const trigger = screen.getByRole('button', { name: '切换应用，当前 项目管理' })
    fireEvent.pointerDown(trigger, { button: 0, ctrlKey: false, pointerId: 1, pointerType: 'mouse' })
    fireEvent.click(await screen.findByText('Ruan 管理后台'))

    await waitFor(() => {
      expect(mockToastError).toHaveBeenCalled()
    })
    expect(mockPush).not.toHaveBeenCalled()
  })
})
