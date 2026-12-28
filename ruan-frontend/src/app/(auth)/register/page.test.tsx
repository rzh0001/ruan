import { afterEach, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

jest.mock('@/lib/auth', () => ({
  authApi: {
    register: jest.fn(),
    getPasswordPolicy: jest.fn(),
  },
}))

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
  },
}))

const navigationModule = jest.requireMock<typeof import('next/navigation')>('next/navigation')

import RegisterPage from '@/app/(auth)/register/page'
import { authApi } from '@/lib/auth'
import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import type { PasswordPolicy } from '@/types/auth'

const mockedRegister = authApi.register as unknown as ReturnType<typeof jest.fn>
const mockedPolicy = authApi.getPasswordPolicy as unknown as ReturnType<typeof jest.fn>
const mockedGet = apiClient.get as unknown as ReturnType<typeof jest.fn>

const policy: PasswordPolicy = {
  minLength: 8,
  maxLength: 32,
  requireUpper: true,
  requireLower: true,
  requireDigit: true,
  requireSpecial: false,
  expireDays: 90,
  historyCount: 5,
  registerEnabled: true,
}

async function waitForPolicyReady() {
  await waitFor(() => {
    expect(screen.getByRole('button', { name: /^注册$/ }).hasAttribute('disabled')).toBe(false)
  })
}

async function fillAndSubmit() {
  await waitForPolicyReady()
  fireEvent.change(screen.getByLabelText('登录名'), { target: { value: 'lisi' } })
  fireEvent.change(screen.getByLabelText('邮箱'), { target: { value: 'lisi@example.com' } })
  fireEvent.change(screen.getByLabelText('密码'), { target: { value: 'Abcd1234' } })
  fireEvent.change(screen.getByLabelText('确认密码'), { target: { value: 'Abcd1234' } })
  fireEvent.click(screen.getByRole('button', { name: /^注册$/ }))
}

describe('RegisterPage', () => {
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
    mockedPolicy.mockResolvedValue({ data: policy })
    mockedGet.mockResolvedValue({ data: [] })
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('渲染注册表单与密码眼睛按钮', async () => {
    render(<RegisterPage />)

    expect(screen.getByText('创建账号')).not.toBeNull()
    await waitForPolicyReady()
    expect(screen.getByLabelText('登录名')).not.toBeNull()
    expect(screen.getByLabelText('昵称（选填）')).not.toBeNull()
    expect(screen.getByLabelText('邮箱')).not.toBeNull()
    expect(screen.getByLabelText('密码')).not.toBeNull()
    expect(screen.getByLabelText('确认密码')).not.toBeNull()
    expect(screen.getAllByRole('button', { name: '显示密码' }).length).toBe(2)
  })

  it('注册成功后展示成功提示页（查收激活邮件 + 前往登录）', async () => {
    mockedRegister.mockResolvedValue({ data: true })
    render(<RegisterPage />)

    await fillAndSubmit()

    await waitFor(() => {
      expect(mockedRegister).toHaveBeenCalled()
    })
    expect(await screen.findByText('注册成功')).not.toBeNull()
    expect(screen.getByText('lisi')).not.toBeNull()
    expect(screen.getByText(/请查收注册邮箱中的激活邮件/)).not.toBeNull()
    expect(screen.getByRole('link', { name: '前往登录' }).getAttribute('href')).toBe('/login')
    // 注册成功后不再展示表单
    expect(screen.queryByLabelText('登录名')).toBeNull()
  })

  it('已登录用户访问注册页：跳转 dashboard', async () => {
    useAuthStore.setState({
      token: 'token-1',
      user: { id: 'u-1', loginName: 'admin', nickname: '管理员', email: 'a@b.c', permissions: [], roles: [] },
      isAuthenticated: true,
      mustChangePassword: false,
    })
    render(<RegisterPage />)

    await waitFor(() => {
      expect(replaceMock).toHaveBeenCalledWith('/dashboard')
    })
  })
})
