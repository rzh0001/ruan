import { beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { toast } from 'sonner'

import {
  DeptSwitcher,
  invalidateDeptScopedQueries,
  resolveCurrentDept,
  shouldInvalidateQuery,
} from '@/components/DeptSwitcher'
import { applyAuthStorageChange, useAuthStore } from '@/stores/auth'
import { authApi } from '@/lib/auth'
import { redirectToLogin } from '@/utils/auth-utils'
import type { LoginAccount } from '@/types/auth'

// 仅替换跳转行为；setAuthFailureHandler / handleAuthFailure 保持真实实现，
// 保证 stores/auth.ts 注册的 401 回调在真实 401 链路中生效（见 auth-utils.401.test.ts）。
jest.mock('@/utils/auth-utils', () => {
  const actual = jest.requireActual<typeof import('@/utils/auth-utils')>(
    '@/utils/auth-utils'
  )
  return { ...actual, redirectToLogin: jest.fn() }
})
jest.mock('@/lib/auth', () => ({
  authApi: {
    switchDept: jest.fn(),
    logout: jest.fn(),
  },
}))

const toastSuccess = toast.success as unknown as ReturnType<typeof jest.fn>

// jsdom 缺少 Radix DropdownMenu 需要的指针/滚动 API，补齐后 fireEvent 才能打开菜单并触发 onSelect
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

const mockedSwitchDept = authApi.switchDept as unknown as ReturnType<typeof jest.fn>
const mockedLogout = authApi.logout as unknown as ReturnType<typeof jest.fn>

const baseUser: LoginAccount = {
  id: 'u-1',
  loginName: 'zhangsan',
  nickname: '张三',
  email: 'zhangsan@example.com',
  permissions: [],
  roles: ['user'],
  deptId: 'dept-1',
  deptName: '研发部',
  availableDepts: [
    { deptId: 'dept-1', deptName: '研发部', current: true },
    { deptId: 'dept-2', deptName: '市场部', positionName: '专员' },
  ],
  currentDeptId: 'dept-1',
  dataScope: 2,
}

const renderWithClient = (ui: React.ReactNode, queryClient: QueryClient) =>
  render(<QueryClientProvider client={queryClient}>{ui}</QueryClientProvider>)

describe('shouldInvalidateQuery', () => {
  it('失效部门相关的业务查询', () => {
    expect(shouldInvalidateQuery(['orders', { status: 'paid' }])).toBe(true)
    expect(shouldInvalidateQuery(['users'])).toBe(true)
    expect(shouldInvalidateQuery('orders')).toBe(true)
  })

  it('保留导航菜单与字典等静态查询', () => {
    expect(shouldInvalidateQuery(['navigation-menu', 'header'])).toBe(false)
    expect(shouldInvalidateQuery(['sysDict', 'sex'])).toBe(false)
    expect(shouldInvalidateQuery(['sysDictData', '1'])).toBe(false)
    expect(shouldInvalidateQuery(['dictData', 'sex'])).toBe(false)
    expect(shouldInvalidateQuery(['sysMenu', 'tree'])).toBe(false)
  })
})

describe('invalidateDeptScopedQueries', () => {
  it('失效业务查询但保留静态查询', async () => {
    const queryClient = new QueryClient()
    queryClient.setQueryData(['orders'], [1])
    queryClient.setQueryData(['navigation-menu'], ['菜单'])

    await invalidateDeptScopedQueries(queryClient)

    expect(queryClient.getQueryState(['orders'])?.isInvalidated).toBe(true)
    expect(queryClient.getQueryState(['navigation-menu'])?.isInvalidated).toBe(false)
  })
})

describe('resolveCurrentDept', () => {
  it('优先使用后端的 current 标记', () => {
    const depts = [
      { deptId: 'a', deptName: 'A' },
      { deptId: 'b', deptName: 'B', current: true },
    ]
    expect(resolveCurrentDept(depts, 'a')?.deptId).toBe('b')
  })

  it('无 current 标记时按 currentDeptId 回退匹配', () => {
    const depts = [
      { deptId: 'a', deptName: 'A' },
      { deptId: 'b', deptName: 'B' },
    ]
    expect(resolveCurrentDept(depts, 'b')?.deptId).toBe('b')
    expect(resolveCurrentDept(depts, 'c')).toBeUndefined()
  })
})

describe('DeptSwitcher 组件', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    useAuthStore.setState({ user: baseUser })
    localStorage.clear()
  })

  it('多部门时展示当前部门', () => {
    renderWithClient(<DeptSwitcher />, new QueryClient())
    expect(screen.getByText('研发部')).not.toBeNull()
  })

  it('单部门时不渲染切换入口', () => {
    useAuthStore.setState({
      user: { ...baseUser, availableDepts: [{ deptId: 'dept-1', current: true }] },
    })
    const { container } = renderWithClient(<DeptSwitcher />, new QueryClient())
    expect(container.firstChild).toBeNull()
  })

  it('其他窗口切换部门时同步本窗口 user', () => {
    const queryClient = new QueryClient()
    renderWithClient(<DeptSwitcher />, queryClient)
    const updated = {
      ...baseUser,
      currentDeptId: 'dept-2',
      availableDepts: baseUser.availableDepts?.map((d) => ({
        ...d,
        current: d.deptId === 'dept-2',
      })),
    }
    act(() => {
      window.dispatchEvent(
        new StorageEvent('storage', {
          key: 'auth-storage',
          newValue: JSON.stringify({
            state: { token: 'token-1', user: updated, isAuthenticated: true },
            version: 0,
          }),
        })
      )
    })
    expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-2')
    expect(screen.getByText('市场部')).not.toBeNull()
  })

  it('其他窗口退出登录时同步登出并跳转登录页', () => {
    renderWithClient(<DeptSwitcher />, new QueryClient())
    act(() => {
      window.dispatchEvent(
        new StorageEvent('storage', { key: 'auth-storage', newValue: null })
      )
    })
    expect(useAuthStore.getState().user).toBeNull()
    const redirectMock = redirectToLogin as unknown as ReturnType<typeof jest.fn>
    expect(redirectMock).toHaveBeenCalledTimes(1)
  })

  it('两个实例中一个卸载后 storage 监听仍然有效', () => {
    const removeSpy = jest.spyOn(window, 'removeEventListener')
    const { unmount } = renderWithClient(<DeptSwitcher />, new QueryClient())
    renderWithClient(<DeptSwitcher />, new QueryClient())

    unmount()
    expect(removeSpy.mock.calls.filter(([type]) => type === 'storage')).toHaveLength(0)

    act(() => {
      window.dispatchEvent(
        new StorageEvent('storage', {
          key: 'auth-storage',
          newValue: JSON.stringify({
            state: {
              token: 'token-1',
              user: { ...baseUser, currentDeptId: 'dept-2' },
              isAuthenticated: true,
            },
            version: 0,
          }),
        })
      )
    })
    expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-2')
    removeSpy.mockRestore()
  })

  it('两个实例共享同一 QueryClient：跨窗口同步时失效只调用一次', () => {
    // 真实场景：DashboardLayout 的 chip 与 submenu 共用 Providers 的单例 QueryClient
    const sharedClient = new QueryClient()
    const invalidateSpy = jest.spyOn(sharedClient, 'invalidateQueries')

    renderWithClient(<DeptSwitcher />, sharedClient)
    renderWithClient(<DeptSwitcher />, sharedClient)

    act(() => {
      window.dispatchEvent(
        new StorageEvent('storage', {
          key: 'auth-storage',
          newValue: JSON.stringify({
            state: {
              token: 'token-1',
              user: { ...baseUser, currentDeptId: 'dept-2' },
              isAuthenticated: true,
            },
            version: 0,
          }),
        })
      )
    })

    expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-2')
    expect(invalidateSpy).toHaveBeenCalledTimes(1)
  })
})

describe('auth store 会话一致性', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    localStorage.clear()
    useAuthStore.setState({
      token: 'token-1',
      user: baseUser,
      isAuthenticated: true,
      switchingDeptId: null,
    })
  })

  it('登出会调用后端并使本地会话失效', () => {
    mockedLogout.mockResolvedValue('ok')
    act(() => {
      useAuthStore.getState().logout()
    })
    expect(mockedLogout).toHaveBeenCalledTimes(1)
    expect(useAuthStore.getState().user).toBeNull()
    expect(useAuthStore.getState().isAuthenticated).toBe(false)
  })

  it('连续切部门只接受最后一次响应', async () => {
    let resolveFirst!: (value: unknown) => void
    let resolveSecond!: (value: unknown) => void
    mockedSwitchDept
      .mockImplementationOnce(() => new Promise((resolve) => { resolveFirst = resolve }))
      .mockImplementationOnce(() => new Promise((resolve) => { resolveSecond = resolve }))

    const first = useAuthStore.getState().switchDept('dept-1')
    const second = useAuthStore.getState().switchDept('dept-2')

    await act(async () => {
      resolveFirst({ data: { ...baseUser, currentDeptId: 'dept-1' } })
      await first
      resolveSecond({ data: { ...baseUser, currentDeptId: 'dept-2' } })
      await second
    })

    expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-2')
  })

  it('跨窗口变更使在途切部门响应失效（seq 递增）', async () => {
    let resolveSwitch!: (value: unknown) => void
    mockedSwitchDept.mockImplementationOnce(
      () => new Promise((resolve) => { resolveSwitch = resolve })
    )

    const pending = useAuthStore.getState().switchDept('dept-2')
    expect(useAuthStore.getState().switchingDeptId).toBe('dept-2')

    const accepted = applyAuthStorageChange(JSON.stringify({
      state: {
        token: 'token-2',
        user: { ...baseUser, currentDeptId: 'dept-x' },
        isAuthenticated: true,
      },
      version: 0,
    }))
    expect(accepted).toBe(true)
    expect(useAuthStore.getState().switchingDeptId).toBeNull()

    await act(async () => {
      resolveSwitch({ data: { ...baseUser, currentDeptId: 'dept-2' } })
      expect(await pending).toBeNull()
    })
    expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-x')
  })

  it('应用跨窗口变更后不回写 auth-storage（避免事件自激）', () => {
    localStorage.setItem('auth-storage', 'SENTINEL')
    const accepted = applyAuthStorageChange(
      JSON.stringify({
        state: {
          token: 'token-2',
          user: { ...baseUser, currentDeptId: 'dept-2' },
          isAuthenticated: true,
        },
        version: 0,
      })
    )
    expect(accepted).toBe(true)
    expect(localStorage.getItem('auth-storage')).toBe('SENTINEL')
  })
})

describe('DeptSwitcher UI 点击链路', () => {
  /** fireEvent 打开指定实例的 Radix 菜单 */
  const openMenu = (instanceIndex = 0) => {
    fireEvent.pointerDown(screen.getAllByRole('button')[instanceIndex], {
      button: 0,
      ctrlKey: false,
      pointerId: 1,
      pointerType: 'mouse',
    })
  }

  /** 返回指定部门的菜单项元素（菜单已由 openMenu 打开） */
  const getMenuItem = (deptName: string) => {
    const item = screen.getByText(deptName).closest('[data-slot="dropdown-menu-item"]')
    if (!item) throw new Error(`找不到部门菜单项: ${deptName}`)
    return item as HTMLElement
  }

  /** 打开菜单并返回指定部门的菜单项元素 */
  const openMenuAndGetItem = (deptName: string, instanceIndex = 0) => {
    openMenu(instanceIndex)
    return getMenuItem(deptName)
  }

  beforeEach(() => {
    jest.clearAllMocks()
    localStorage.clear()
    useAuthStore.setState({
      token: 'token-1',
      user: baseUser,
      isAuthenticated: true,
      switchingDeptId: null,
    })
  })

  it('点击菜单项切换部门：更新 store.user、按前缀失效查询并 toast 成功', async () => {
    const queryClient = new QueryClient()
    const invalidateSpy = jest.spyOn(queryClient, 'invalidateQueries')
    const switchedAccount: LoginAccount = {
      ...baseUser,
      currentDeptId: 'dept-2',
      availableDepts: baseUser.availableDepts?.map((dept) => ({
        ...dept,
        current: dept.deptId === 'dept-2',
      })),
    }
    mockedSwitchDept.mockResolvedValueOnce({ data: switchedAccount })

    renderWithClient(<DeptSwitcher />, queryClient)
    fireEvent.click(openMenuAndGetItem('市场部'))

    await waitFor(() => {
      expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-2')
      expect(mockedSwitchDept).toHaveBeenCalledTimes(1)
      expect(invalidateSpy).toHaveBeenCalledTimes(1)
    })

    expect(mockedSwitchDept).toHaveBeenCalledWith({ deptId: 'dept-2' })
    // invalidate 按谓词调用：业务查询失效，静态查询（导航/字典）保留
    const predicate = invalidateSpy.mock.calls[0][0]?.predicate as
      | ((query: { queryKey: unknown[] }) => boolean)
      | undefined
    expect(predicate).toBeDefined()
    expect(predicate?.({ queryKey: ['orders', { status: 'paid' }] })).toBe(true)
    expect(predicate?.({ queryKey: ['navigation-menu'] })).toBe(false)
    expect(predicate?.({ queryKey: ['sysDict', 'sex'] })).toBe(false)
    expect(toastSuccess).toHaveBeenCalledTimes(1)
    expect(toastSuccess).toHaveBeenCalledWith(expect.stringContaining('市场部'))
  })

  it('两个实例持不同 QueryClient：切换实例失效自身缓存，跨窗口同步失效另一实例缓存', async () => {
    const clientA = new QueryClient()
    const clientB = new QueryClient()
    const invalidateA = jest.spyOn(clientA, 'invalidateQueries')
    const invalidateB = jest.spyOn(clientB, 'invalidateQueries')
    const switchedAccount: LoginAccount = {
      ...baseUser,
      currentDeptId: 'dept-2',
      availableDepts: baseUser.availableDepts?.map((dept) => ({
        ...dept,
        current: dept.deptId === 'dept-2',
      })),
    }
    mockedSwitchDept.mockResolvedValue({ data: switchedAccount })

    renderWithClient(<DeptSwitcher />, clientA)
    renderWithClient(<DeptSwitcher />, clientB)

    fireEvent.click(openMenuAndGetItem('市场部', 0))
    await waitFor(() => expect(useAuthStore.getState().user?.currentDeptId).toBe('dept-2'))
    expect(invalidateA).toHaveBeenCalledTimes(1)
    expect(mockedSwitchDept).toHaveBeenCalledWith({ deptId: 'dept-2' })

    // 另一实例经 storage 事件同步失效自己的 QueryClient
    act(() => {
      window.dispatchEvent(
        new StorageEvent('storage', {
          key: 'auth-storage',
          newValue: JSON.stringify({
            state: { token: 'token-1', user: switchedAccount, isAuthenticated: true },
            version: 0,
          }),
        })
      )
    })
    await waitFor(() => expect(invalidateB).toHaveBeenCalledTimes(1))
  })
})
