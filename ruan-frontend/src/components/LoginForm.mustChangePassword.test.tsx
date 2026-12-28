import { afterEach, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { LoginForm } from '@/components/LoginForm'
import { authApi } from '@/lib/auth'
import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import type { LoginAccount, LoginRes } from '@/types/auth'

jest.mock('@/lib/auth', () => ({
  authApi: {
    login: jest.fn(),
  },
}))

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
  },
}))

const mockedLogin = authApi.login as unknown as ReturnType<typeof jest.fn>
const mockedGet = apiClient.get as unknown as ReturnType<typeof jest.fn>

const navigationModule = jest.requireMock<typeof import('next/navigation')>('next/navigation')

const account: LoginAccount = {
  id: 'u-1',
  loginName: 'admin',
  nickname: '管理员',
  email: 'admin@example.com',
  permissions: [],
  roles: ['admin'],
}

describe('LoginForm mustChangePassword 引导', () => {
  const replaceMock = jest.fn()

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
    jest.spyOn(navigationModule, 'useSearchParams').mockReturnValue({
      get: () => null,
    } as unknown as ReturnType<typeof navigationModule.useSearchParams>)
    mockedGet.mockResolvedValue({ data: [] })
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  async function submitLogin() {
    render(<LoginForm />)
    fireEvent.change(screen.getByPlaceholderText('请输入登录名'), { target: { value: 'admin' } })
    fireEvent.change(screen.getByPlaceholderText('请输入密码'), { target: { value: 'admin123' } })
    fireEvent.click(screen.getByRole('button', { name: /登录/ }))
  }

  it('mustChangePassword=true 时不跳转 dashboard，只置位 store', async () => {
    const loginRes: LoginRes = { accessToken: 'token-1', account, mustChangePassword: true }
    mockedLogin.mockResolvedValue({ data: loginRes })

    await submitLogin()

    await waitFor(() => {
      expect(useAuthStore.getState().mustChangePassword).toBe(true)
    })
    expect(useAuthStore.getState().isAuthenticated).toBe(true)
    expect(replaceMock).not.toHaveBeenCalled()
  })

  it('普通登录（无 mustChangePassword）跳转 dashboard', async () => {
    const loginRes: LoginRes = { accessToken: 'token-1', account }
    mockedLogin.mockResolvedValue({ data: loginRes })

    await submitLogin()

    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith('/dashboard')
    })
    expect(useAuthStore.getState().mustChangePassword).toBe(false)
  })

  it('无显式目标时按可见应用首个可访问 defaultPath 落地（仅 PM 权限用户进 PM）', async () => {
    mockedGet.mockResolvedValue({
      data: [
        {
          id: 'a1',
          appCode: 'ruan-admin',
          appName: 'Ruan 管理后台',
          basePath: '/',
          defaultPath: '/dashboard',
          sortOrder: 10,
          status: 1,
        },
        {
          id: 'a2',
          appCode: 'pm-workspace',
          appName: '项目管理',
          basePath: '/pm',
          defaultPath: '/pm/project',
          sortOrder: 20,
          status: 1,
        },
      ],
    })
    const userAccount: LoginAccount = {
      ...account,
      roles: ['user'],
      permissions: ['pm:module:access'],
    }
    mockedLogin.mockResolvedValue({
      data: { accessToken: 'token-1', account: userAccount },
    })

    await submitLogin()

    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith('/pm/project')
    })
  })

  it('普通登录带 redirect 参数时跳到站内目标页', async () => {
    window.history.replaceState({}, '', '/login?redirect=%2Fsystem%2Faccount')
    try {
      const loginRes: LoginRes = { accessToken: 'token-1', account }
      mockedLogin.mockResolvedValue({ data: loginRes })

      await submitLogin()

      await waitFor(() => {
        expect(replaceMock).toHaveBeenCalledWith('/system/account')
      })
    } finally {
      window.history.replaceState({}, '', '/')
    }
  })

  it('redirect 为外站 / 协议相对地址时回退 dashboard（防开放重定向）', async () => {
    window.history.replaceState({}, '', '/login?redirect=%2F%2Fevil.com%2Fsteal')
    try {
      const loginRes: LoginRes = { accessToken: 'token-1', account }
      mockedLogin.mockResolvedValue({ data: loginRes })

      await submitLogin()

      await waitFor(() => {
        expect(replaceMock).toHaveBeenCalledWith('/dashboard')
      })
    } finally {
      window.history.replaceState({}, '', '/')
    }
  })

  it('登录页提供「没有账号？立即注册」入口', () => {
    render(<LoginForm />)

    const registerLink = screen.getByRole('link', { name: '立即注册' })
    expect(registerLink.getAttribute('href')).toBe('/register')
  })
})
