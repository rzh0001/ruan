import { afterEach, beforeEach, describe, expect, it, jest } from '@jest/globals'

import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import { isMustChangePasswordError } from '@/utils/auth-utils'
import type { LoginAccount, LoginRes } from '@/types/auth'

/**
 * 「必须先修改密码」链路回归测试。
 *
 * 1. 登录响应 mustChangePassword=true → store 置位，LoginForm 不跳 dashboard；
 * 2. 任意接口被 MustChangePasswordInterceptor 拦截（业务异常文案含「必须先修改密码」）
 *    → client 响应拦截器命中 handleMustChangePassword → store 置位（全局弹窗出现）；
 * 3. 改密成功后 setMustChangePassword(false) 放行。
 *
 * 与 auth-utils.401.test.ts 一致：只替换 axios 适配器，让真实拦截器生效。
 */
type AdapterConfig = {
  url?: string
  method?: string
  data?: string
  headers?: Record<string, string>
}
const adapterMock = jest.fn<(config: AdapterConfig) => Promise<unknown>>()
;(apiClient.defaults as { adapter?: unknown }).adapter = adapterMock

const account: LoginAccount = {
  id: 'u-1',
  loginName: 'admin',
  nickname: '管理员',
  email: 'admin@example.com',
  permissions: [],
  roles: ['admin'],
}

/** 业务异常响应：HTTP 200 + code=400 + message 含「必须先修改密码」 */
const mustChangePasswordResponse = {
  data: {
    code: 400,
    message: '必须先修改密码（首次登录或密码已过期），完成后方可使用其他功能',
  },
  status: 200,
  statusText: 'OK',
  headers: {},
  config: { url: '/api/system/sys-menu/navigation', method: 'get', headers: {} },
}

describe('isMustChangePasswordError', () => {
  it('识别后端拦截器文案', () => {
    expect(
      isMustChangePasswordError('必须先修改密码（首次登录或密码已过期），完成后方可使用其他功能')
    ).toBe(true)
  })

  it('普通业务错误不误判', () => {
    expect(isMustChangePasswordError('菜单加载失败')).toBe(false)
    expect(isMustChangePasswordError(undefined)).toBe(false)
    expect(isMustChangePasswordError(null)).toBe(false)
  })

  it('识别专用错误码', () => {
    expect(isMustChangePasswordError(undefined, 'MUST_CHANGE_PASSWORD')).toBe(true)
  })
})

describe('登录 mustChangePassword 与全局兜底', () => {
  let consoleErrorSpy: ReturnType<typeof jest.spyOn>

  beforeEach(() => {
    jest.clearAllMocks()
    localStorage.clear()
    consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation(() => {})
    useAuthStore.setState({
      token: null,
      user: null,
      isAuthenticated: false,
      mustChangePassword: false,
      switchingDeptId: null,
    })
  })

  afterEach(() => {
    consoleErrorSpy.mockRestore()
  })

  it('login 收到 mustChangePassword=true 时置位 store', () => {
    const res: LoginRes = {
      accessToken: 'token-1',
      account,
      mustChangePassword: true,
    }
    useAuthStore.getState().login(res)
    expect(useAuthStore.getState().mustChangePassword).toBe(true)
    expect(useAuthStore.getState().isAuthenticated).toBe(true)
  })

  it('login 未带 mustChangePassword 时默认为 false', () => {
    useAuthStore.getState().login({ accessToken: 'token-1', account })
    expect(useAuthStore.getState().mustChangePassword).toBe(false)
  })

  it('任意接口命中「必须先修改密码」业务异常 → 置位 mustChangePassword，且不清会话', async () => {
    useAuthStore.getState().login({ accessToken: 'token-1', account })
    adapterMock.mockResolvedValueOnce(mustChangePasswordResponse)

    await expect(apiClient.get('/api/system/sys-menu/navigation')).rejects.toBeInstanceOf(Error)

    const state = useAuthStore.getState()
    expect(state.mustChangePassword).toBe(true)
    // 拦截不是会话失效：token 仍保留，用户仍处于已登录（受限）状态
    expect(state.isAuthenticated).toBe(true)
    expect(state.token).toBe('token-1')
    expect(localStorage.getItem('token')).toBe('token-1')
  })

  it('setMustChangePassword(false) 后放行（改密成功）', () => {
    useAuthStore.getState().login({ accessToken: 'token-1', account, mustChangePassword: true })
    expect(useAuthStore.getState().mustChangePassword).toBe(true)
    useAuthStore.getState().setMustChangePassword(false)
    expect(useAuthStore.getState().mustChangePassword).toBe(false)
  })

  it('logout 清空 mustChangePassword 状态', () => {
    useAuthStore.getState().login({ accessToken: 'token-1', account, mustChangePassword: true })
    useAuthStore.getState().logout()
    expect(useAuthStore.getState().mustChangePassword).toBe(false)
    expect(useAuthStore.getState().isAuthenticated).toBe(false)
  })
})
