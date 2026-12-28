import { afterEach, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { Providers } from '@/components/Providers'
import { authApi } from '@/lib/auth'
import { useAuthStore } from '@/stores/auth'

/**
 * 强制改密成功后的跳转回归测试。
 *
 * 背景：用户从受保护页被重定向到 /login?redirect=/system/account 并带 mustChangePassword 登录后，
 * 停留登录页由全局弹窗引导改密；改密成功必须跳到 redirect 指定的站内页，而不是固定 dashboard。
 * 同时 redirect 必须经站内白名单校验，防止开放重定向。
 */

jest.mock('@/lib/auth', () => ({
  authApi: {
    changePassword: jest.fn(),
    getPasswordPolicy: jest.fn(),
    logout: jest.fn(),
  },
}))

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: () => Promise.resolve({ data: [] }),
  },
}))

// jest.setup 把 sonner 模拟成没有 Toaster 的版本，Providers 会渲染 <Toaster />
jest.mock('sonner', () => ({
  toast: { success: jest.fn(), error: jest.fn(), warning: jest.fn(), info: jest.fn() },
  Toaster: () => null,
}))

const navigationModule = jest.requireMock<typeof import('next/navigation')>('next/navigation')

const replaceMock = jest.fn()

const changePasswordMock = authApi.changePassword as unknown as ReturnType<typeof jest.fn>
const getPasswordPolicyMock = authApi.getPasswordPolicy as unknown as ReturnType<typeof jest.fn>

describe('Providers 强制改密成功后跳转', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    localStorage.clear()
    useAuthStore.setState({
      token: null,
      user: null,
      isAuthenticated: false,
      mustChangePassword: false,
      switchingDeptId: null,
    })
    jest.spyOn(navigationModule, 'useRouter').mockReturnValue({
      push: jest.fn(),
      replace: replaceMock,
      back: jest.fn(),
      forward: jest.fn(),
      refresh: jest.fn(),
      prefetch: jest.fn(),
    })
    getPasswordPolicyMock.mockResolvedValue({
      data: {
        minLength: 8,
        maxLength: 20,
        requireUppercase: false,
        requireLowercase: false,
        requireDigit: false,
        requireSpecial: false,
      },
    })
    changePasswordMock.mockResolvedValue({ data: 'ok' })
  })

  afterEach(() => {
    jest.restoreAllMocks()
    window.history.replaceState({}, '', '/')
  })

  async function renderForceChangePassword() {
    useAuthStore.setState({
      token: 'token-1',
      user: {
        id: 'u-1',
        loginName: 'admin',
        nickname: '管理员',
        email: 'admin@example.com',
        permissions: [],
        roles: ['admin'],
      },
      isAuthenticated: true,
      mustChangePassword: true,
    })
    render(
      <Providers>
        <div>页面内容</div>
      </Providers>
    )
  }

  async function fillAndSubmit() {
    // 等待密码策略加载完成，按钮可用
    await waitFor(() => {
      expect(screen.getByRole('button', { name: /修改密码/ }).hasAttribute('disabled')).toBe(false)
    })
    fireEvent.change(screen.getByPlaceholderText('请输入原密码'), { target: { value: 'OldPass123' } })
    fireEvent.change(screen.getByPlaceholderText('请输入新密码'), { target: { value: 'NewPass123' } })
    fireEvent.change(screen.getByPlaceholderText('请再次输入新密码'), { target: { value: 'NewPass123' } })
    fireEvent.click(screen.getByRole('button', { name: /修改密码/ }))

    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalled()
    })
  }

  it('停留登录页且带 redirect=/system/account：改密成功跳到原目标页', async () => {
    window.history.replaceState({}, '', '/login?redirect=%2Fsystem%2Faccount')
    await renderForceChangePassword()

    await fillAndSubmit()

    expect(replaceMock).toHaveBeenCalledWith('/system/account')
  })

  it('未带 redirect 时改密成功跳 dashboard', async () => {
    window.history.replaceState({}, '', '/login')
    await renderForceChangePassword()

    await fillAndSubmit()

    expect(replaceMock).toHaveBeenCalledWith('/dashboard')
  })

  it('redirect 为外站 / 协议相对地址时回退 dashboard（防开放重定向）', async () => {
    window.history.replaceState({}, '', '/login?redirect=https%3A%2F%2Fevil.com')
    await renderForceChangePassword()

    await fillAndSubmit()

    expect(replaceMock).toHaveBeenCalledWith('/dashboard')
  })

  it('redirect 指向登录页自身时不原地打转，回退 dashboard', async () => {
    window.history.replaceState({}, '', '/login?redirect=%2Flogin')
    await renderForceChangePassword()

    await fillAndSubmit()

    expect(replaceMock).toHaveBeenCalledWith('/dashboard')
  })
})
