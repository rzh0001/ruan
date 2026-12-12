import { afterEach, beforeEach, describe, expect, it, jest } from '@jest/globals'

import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import type { LoginAccount } from '@/types/auth'

/**
 * 真实 401 链路回归测试。
 *
 * 关键点：不 mock setAuthFailureHandler / handleAuthFailure / lib/auth，
 * 让 stores/auth.ts 在模块加载时注册的 401 回调真正生效；只替换 axios 的
 * 传输适配器，使请求在 client.ts 的响应拦截器处命中 401 分支。
 *
 * 链路：store.switchDept -> authApi.switchDept -> apiClient.post
 *   -> 响应拦截器 handleUnauthorized -> handleAuthFailure
 *   -> clearAuthData() + store 注册的 handler（清内存会话）+ redirectToLogin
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
  loginName: 'zhangsan',
  nickname: '张三',
  email: 'zhangsan@example.com',
  permissions: [],
  roles: ['user'],
  deptId: 'dept-1',
  deptName: '研发部',
  currentDeptId: 'dept-1',
  availableDepts: [
    { deptId: 'dept-1', deptName: '研发部', current: true },
    { deptId: 'dept-2', deptName: '市场部' },
  ],
}

const axiosOk = (payload: unknown) => ({
  data: { code: 200, data: payload },
  status: 200,
  statusText: 'OK',
  headers: {},
  config: { url: '/api/auth/switch-dept', method: 'post', headers: {} },
})

const httpUnauthorized = {
  response: {
    status: 401,
    data: { code: 401, message: '会话已失效' },
  },
  config: { url: '/api/auth/switch-dept', method: 'post', headers: {} },
  message: 'Request failed with status code 401',
}

const businessUnauthorized = {
  ...axiosOk(null),
  data: { code: 401, message: '会话已失效' },
}

describe('switchDept 401 完整链路', () => {
  let consoleErrorSpy: ReturnType<typeof jest.spyOn>

  beforeEach(() => {
    jest.clearAllMocks()
    localStorage.clear()
    // jsdom 下 redirectToLogin 触发的 location 跳转与 client.ts 的错误日志属预期副作用
    consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation(() => {})
    adapterMock.mockResolvedValue(axiosOk(account))

    useAuthStore.setState({
      token: 'token-1',
      user: account,
      isAuthenticated: true,
      switchingDeptId: null,
    })
    localStorage.setItem('token', 'token-1')
    localStorage.setItem('user', JSON.stringify(account))
    localStorage.setItem(
      'auth-storage',
      JSON.stringify({
        state: { token: 'token-1', user: account, isAuthenticated: true },
        version: 0,
      })
    )
  })

  afterEach(() => {
    consoleErrorSpy.mockRestore()
  })

  it('HTTP 401 响应清空内存会话、token 与 localStorage', async () => {
    adapterMock.mockRejectedValueOnce(httpUnauthorized)

    await expect(useAuthStore.getState().switchDept('dept-2')).rejects.toBeInstanceOf(Error)

    const state = useAuthStore.getState()
    expect(state.user).toBeNull()
    expect(state.token).toBeNull()
    expect(state.isAuthenticated).toBe(false)
    expect(state.switchingDeptId).toBeNull()
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('user')).toBeNull()
    expect(localStorage.getItem('auth-storage')).toBeNull()

    // 确认请求确实经过真实 axios 适配器（携带 token 与正确请求体）
    expect(adapterMock).toHaveBeenCalledTimes(1)
    const config = adapterMock.mock.calls[0][0]
    expect(config.url).toContain('/api/auth/switch-dept')
    expect(config.headers?.Authorization).toBe('Bearer token-1')
    expect(JSON.parse(config.data ?? '{}')).toEqual({ deptId: 'dept-2' })
  })

  it('业务码 401（HTTP 200 + code=401）同样清空会话', async () => {
    adapterMock.mockResolvedValueOnce(businessUnauthorized)

    await expect(useAuthStore.getState().switchDept('dept-2')).rejects.toBeInstanceOf(Error)

    expect(useAuthStore.getState().user).toBeNull()
    expect(useAuthStore.getState().isAuthenticated).toBe(false)
    expect(localStorage.getItem('auth-storage')).toBeNull()
  })

  it('401 使在途切换序号失效：晚到的成功响应不得回写会话', async () => {
    adapterMock.mockRejectedValueOnce(httpUnauthorized)

    await expect(useAuthStore.getState().switchDept('dept-2')).rejects.toBeInstanceOf(Error)

    // 401 已清空会话并递增 seq；之后即使有成功响应被伪造为已返回，也不得恢复 user
    const result = await useAuthStore.getState().switchDept('dept-1')
    expect(result).toBeNull()
    expect(useAuthStore.getState().user).toBeNull()
  })
})
