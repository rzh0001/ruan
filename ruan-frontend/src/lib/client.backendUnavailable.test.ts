import { afterEach, beforeEach, describe, expect, it, jest } from '@jest/globals'

import {
  apiClient,
  BACKEND_ORIGIN,
  BACKEND_UNAVAILABLE_HINT,
  BACKEND_UNAVAILABLE_MESSAGE,
  DEFAULT_BACKEND_ORIGIN,
  isBackendUnavailableError,
} from '@/lib/client'

/**
 * 后端不可用错误拦截器回归测试。
 *
 * 只替换 axios 传输适配器，让 client.ts 的响应拦截器真实生效：
 * 1. 网络层失败（无 response，ERR_NETWORK / ECONNABORTED）→ 明确中文提示 + 原始 error 保留；
 * 2. 请求取消（无 response，ERR_CANCELED）不误判为后端不可用；
 * 3. HTTP 5xx + 字符串响应体（500/502/503/504 代理/网关失败，非 JSON）→ 明确中文提示；
 * 4. 正常业务错误（JSON code/message）与 401/「必须先修改密码」流程不受影响；
 * 5. 不再有全局 banner / 可用性 store：拦截器只负责把错误改写成中文文案，交给表单错误区 / toast 展示。
 */
type AdapterConfig = {
  url?: string
  method?: string
  data?: string
  headers?: Record<string, string>
}
const adapterMock = jest.fn<(config: AdapterConfig) => Promise<unknown>>()
;(apiClient.defaults as { adapter?: unknown }).adapter = adapterMock

/** 网络层失败：axios 无 response，仅 message */
const networkError = () => {
  const err = new Error('Network Error') as Error & { config?: unknown; code?: string; request?: unknown }
  err.code = 'ERR_NETWORK'
  err.config = { url: '/api/auth/login', method: 'post', headers: {} }
  err.request = {}
  return err
}

/** 主动取消：无 response，code=ERR_CANCELED */
const canceledError = () => {
  const err = new Error('canceled') as Error & { config?: unknown; code?: string; request?: unknown }
  err.code = 'ERR_CANCELED'
  err.config = { url: '/api/system/sys-account/page', method: 'get', headers: {} }
  err.request = {}
  return err
}

/** 超时：无 response，code=ECONNABORTED */
const timeoutError = () => {
  const err = new Error('timeout of 10000ms exceeded') as Error & { config?: unknown; code?: string; request?: unknown }
  err.code = 'ECONNABORTED'
  err.config = { url: '/api/system/sys-account/page', method: 'get', headers: {} }
  err.request = {}
  return err
}

/** Next 代理失败：HTTP 500 + 纯文本 Internal Server Error（非 JSON） */
const proxy500TextError = () => ({
  message: 'Request failed with status code 500',
  config: { url: '/api/auth/login', method: 'post', headers: {} },
  response: {
    status: 500,
    statusText: 'Internal Server Error',
    data: 'Internal Server Error',
    headers: {},
    config: { url: '/api/auth/login', method: 'post', headers: {} },
  },
})

/** 网关/Ingress 在后端挂掉时的 502/503/504 纯文本或 HTML 错误响应（非后端 JSON） */
const gatewayError = (status: 502 | 503 | 504, data: string = status === 502 ? 'Bad Gateway' : status === 503 ? 'Service Temporarily Unavailable' : 'Gateway Timeout') => ({
  message: `Request failed with status code ${status}`,
  config: { url: '/api/system/sys-account/page', method: 'get', headers: {} },
  response: {
    status,
    statusText: data,
    data,
    headers: {},
    config: { url: '/api/system/sys-account/page', method: 'get', headers: {} },
  },
})

/** 后端自身返回的 500 JSON 业务错误（非代理失败），不应被识别为后端不可用 */
const backend500JsonError = () => ({
  message: 'Request failed with status code 500',
  config: { url: '/api/auth/login', method: 'post', headers: {} },
  response: {
    status: 500,
    statusText: 'Internal Server Error',
    data: { code: 500, message: '系统内部错误，请稍后重试' },
    headers: {},
    config: { url: '/api/auth/login', method: 'post', headers: {} },
  },
})

describe('后端不可用文案派生（NEXT_PUBLIC_API_URL）', () => {
  it('未配置时回退默认地址，文案由地址派生且不含写死的 localhost:8000 片段之外的内容', () => {
    expect(DEFAULT_BACKEND_ORIGIN).toBe('http://localhost:8000')
    expect(BACKEND_ORIGIN).toBe(DEFAULT_BACKEND_ORIGIN)
    expect(BACKEND_UNAVAILABLE_HINT).toBe('请确认后端服务已启动')
    expect(BACKEND_UNAVAILABLE_MESSAGE).toBe(
      `后端服务不可用，${BACKEND_UNAVAILABLE_HINT}（${BACKEND_ORIGIN}）`
    )
  })

  it('配置了 NEXT_PUBLIC_API_URL 时地址随之变化（模块重新加载）', () => {
    const original = process.env.NEXT_PUBLIC_API_URL
    process.env.NEXT_PUBLIC_API_URL = 'http://api.example.com:9000'
    try {
      jest.resetModules()
      // eslint-disable-next-line @typescript-eslint/no-require-imports
      const reloaded = require('@/lib/client') as typeof import('@/lib/client')
      expect(reloaded.BACKEND_ORIGIN).toBe('http://api.example.com:9000')
      expect(reloaded.BACKEND_UNAVAILABLE_MESSAGE).toContain('http://api.example.com:9000')
      expect(reloaded.BACKEND_UNAVAILABLE_MESSAGE).not.toContain('localhost:8000')
    } finally {
      process.env.NEXT_PUBLIC_API_URL = original
      jest.resetModules()
    }
  })
})

describe('isBackendUnavailableError', () => {
  it('无 response 的网络层失败（ERR_NETWORK / ECONNABORTED / 无错误码）识别为后端不可用', () => {
    expect(isBackendUnavailableError(networkError())).toBe(true)
    expect(isBackendUnavailableError(timeoutError())).toBe(true)
    expect(isBackendUnavailableError({ message: 'Network Error' })).toBe(true)
  })

  it('请求取消（ERR_CANCELED）不识别为后端不可用', () => {
    expect(isBackendUnavailableError(canceledError())).toBe(false)
    // 带 response 的取消更不是后端不可用
    expect(
      isBackendUnavailableError({ code: 'ERR_CANCELED', response: { status: 200, data: {} } })
    ).toBe(false)
  })

  it('其它明确错误码（非网络/超时/取消）不识别为后端不可用', () => {
    expect(isBackendUnavailableError({ code: 'ERR_BAD_REQUEST', message: 'Bad Request' })).toBe(false)
    expect(isBackendUnavailableError({ code: 'ERR_DEPRECATED' })).toBe(false)
  })

  it('HTTP 500 且响应体是字符串（任意代理返回）识别为后端不可用', () => {
    expect(isBackendUnavailableError(proxy500TextError())).toBe(true)
    expect(
      isBackendUnavailableError({ response: { status: 500, data: '  internal server error ' } })
    ).toBe(true)
    // 网关返回的 HTML 错误页也是字符串，同样视为代理失败
    expect(
      isBackendUnavailableError({
        response: { status: 500, data: '<html><body><h1>500 Internal Server Error</h1></body></html>' },
      })
    ).toBe(true)
    expect(isBackendUnavailableError({ response: { status: 500, data: '' } })).toBe(true)
  })

  it('网关/Ingress 的 502/503/504 纯文本或 HTML 错误页识别为后端不可用', () => {
    expect(isBackendUnavailableError(gatewayError(502))).toBe(true)
    expect(isBackendUnavailableError(gatewayError(503))).toBe(true)
    expect(isBackendUnavailableError(gatewayError(504))).toBe(true)
    expect(
      isBackendUnavailableError({
        response: { status: 502, data: '<html><body><h1>502 Bad Gateway</h1></body></html>' },
      })
    ).toBe(true)
    expect(isBackendUnavailableError({ response: { status: 503, data: '' } })).toBe(true)
  })

  it('后端自身 5xx JSON / 其他 HTTP 错误不识别为后端不可用', () => {
    expect(isBackendUnavailableError(backend500JsonError())).toBe(false)
    expect(
      isBackendUnavailableError({ response: { status: 500, data: { code: 500, message: 'x' } } })
    ).toBe(false)
    // 后端自身 502/503/504 走统一 JSON 包装（带 code）时是业务错误，不误判为不可用
    expect(
      isBackendUnavailableError({ response: { status: 502, data: { code: 502, message: '网关错误' } } })
    ).toBe(false)
    expect(
      isBackendUnavailableError({ response: { status: 503, data: { code: 503, message: '服务繁忙' } } })
    ).toBe(false)
    expect(
      isBackendUnavailableError({ response: { status: 504, data: { code: 504, message: '处理超时' } } })
    ).toBe(false)
    expect(isBackendUnavailableError({ response: { status: 404, data: 'Not Found' } })).toBe(false)
    expect(isBackendUnavailableError(null)).toBe(false)
    expect(isBackendUnavailableError(undefined)).toBe(false)
  })
})

describe('apiClient 响应拦截器：后端不可用错误改写为中文文案', () => {
  let consoleErrorSpy: ReturnType<typeof jest.spyOn>

  beforeEach(() => {
    jest.clearAllMocks()
    consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation(() => {})
  })

  afterEach(() => {
    consoleErrorSpy.mockRestore()
  })

  it('网络层失败（ECONNREFUSED / Network Error）：给出明确中文提示并保留原始 error', async () => {
    const original = networkError()
    adapterMock.mockRejectedValueOnce(original)

    const rejection = apiClient.post('/api/auth/login', { loginName: 'admin', password: 'x' })
    await expect(rejection).rejects.toThrow(BACKEND_UNAVAILABLE_MESSAGE)

    // 拦截器把原始 error 挂在 cause / originalError，并打 console 供调试
    type Rejected = Error & {
      cause?: unknown
      originalError?: unknown
      isBackendUnavailable?: boolean
      status?: number
    }
    const err = (await rejection.catch((e: unknown) => e)) as Rejected
    expect(err.message).toBe(BACKEND_UNAVAILABLE_MESSAGE)
    expect(err.isBackendUnavailable).toBe(true)
    expect(err.cause).toBe(original)
    expect(err.originalError).toBe(original)
    expect(consoleErrorSpy).toHaveBeenCalledWith(
      'Backend unavailable:',
      expect.objectContaining({ url: '/api/auth/login', method: 'post', message: 'Network Error' }),
      original
    )
  })

  it('超时（ECONNABORTED）同样给出中文提示', async () => {
    adapterMock.mockRejectedValueOnce(timeoutError())

    const err = await apiClient
      .get('/api/system/sys-account/page')
      .then(() => null)
      .catch((e: unknown) => e as Error & { isBackendUnavailable?: boolean })

    expect(err?.message).toBe(BACKEND_UNAVAILABLE_MESSAGE)
    expect(err?.isBackendUnavailable).toBe(true)
  })

  it('Next 代理 500 纯文本返回：给出明确中文提示，不再出现 axios 英文报错', async () => {
    adapterMock.mockRejectedValueOnce(proxy500TextError())

    const err = await apiClient
      .post('/api/auth/login', {})
      .then(() => null)
      .catch((e: unknown) => e as Error & { status?: number })

    expect(err?.message).toBe(BACKEND_UNAVAILABLE_MESSAGE)
    expect(err?.message).not.toContain('Request failed with status code 500')
    expect(err?.status).toBe(500)
  })

  it('网关 502/503/504 纯文本返回：同样给出明确中文提示', async () => {
    for (const status of [502, 503, 504] as const) {
      adapterMock.mockRejectedValueOnce(gatewayError(status))
      const err = await apiClient
        .get('/api/system/sys-account/page')
        .then(() => null)
        .catch((e: unknown) => e as Error & { status?: number })
      expect(err?.message).toBe(BACKEND_UNAVAILABLE_MESSAGE)
      expect(err?.status).toBe(status)
    }
  })

  it('请求取消（ERR_CANCELED）不改写成中文提示，保留原错误', async () => {
    const original = canceledError()
    adapterMock.mockRejectedValueOnce(original)

    const err = await apiClient
      .get('/api/system/sys-account/page')
      .then(() => null)
      .catch((e: unknown) => e as Error & { isBackendUnavailable?: boolean })

    expect(err).not.toBeNull()
    expect(err?.message).not.toBe(BACKEND_UNAVAILABLE_MESSAGE)
    expect(err?.message).not.toContain('后端服务不可用')
    expect(err?.isBackendUnavailable).toBeUndefined()
  })

  it('正常业务错误（JSON code/message）不受影响', async () => {
    adapterMock.mockResolvedValueOnce({
      data: { code: 400, message: '账户名已被使用: zhangsan' },
      status: 200,
      statusText: 'OK',
      headers: {},
      config: { url: '/api/auth/register', method: 'post', headers: {} },
    })

    const err = await apiClient
      .post('/api/auth/register', {})
      .then(() => null)
      .catch((e: unknown) => e as Error & { code?: number })

    expect(err?.message).toBe('账户名已被使用: zhangsan')
    expect(err?.code).toBe(400)
  })

  it('业务异常返回真实 HTTP 4xx + JSON 时保留服务端 message/code/status', async () => {
    const cases = [
      { status: 400, code: 400, message: '参数校验失败' },
      { status: 403, code: 403, message: '无项目权限: pm:task:edit' },
      { status: 404, code: 404, message: '任务不存在' },
      { status: 409, code: 409, message: '数据已被其他用户修改，请刷新后重试' },
    ]
    for (const item of cases) {
      adapterMock.mockRejectedValueOnce({
        message: `Request failed with status code ${item.status}`,
        config: { url: '/api/pm/task/1/status', method: 'put', headers: {} },
        response: {
          status: item.status,
          statusText: '',
          data: { code: item.code, message: item.message },
          headers: {},
          config: { url: '/api/pm/task/1/status', method: 'put', headers: {} },
        },
      })

      const err = await apiClient
        .put('/api/pm/task/1/status', {})
        .then(() => null)
        .catch((e: unknown) => e as Error & { code?: number; status?: number })

      expect(err?.message).toBe(item.message)
      expect(err?.code).toBe(item.code)
      expect(err?.status).toBe(item.status)
    }
  })

  it('重复提交 HTTP 409 + body.code=4009 与历史 200 + body.code=4009 均保留业务码', async () => {
    adapterMock.mockRejectedValueOnce({
      message: 'Request failed with status code 409',
      config: { url: '/api/pm/task', method: 'post', headers: {} },
      response: {
        status: 409,
        statusText: 'Conflict',
        data: { code: 4009, message: '重复请求，请勿重复提交' },
        headers: {},
        config: { url: '/api/pm/task', method: 'post', headers: {} },
      },
    })
    const realHttp = await apiClient
      .post('/api/pm/task', {})
      .then(() => null)
      .catch((e: unknown) => e as Error & { code?: number; status?: number })
    expect(realHttp?.message).toBe('重复请求，请勿重复提交')
    expect(realHttp?.code).toBe(4009)
    expect(realHttp?.status).toBe(409)

    adapterMock.mockResolvedValueOnce({
      data: { code: 4009, message: '重复请求，请勿重复提交' },
      status: 200,
      statusText: 'OK',
      headers: {},
      config: { url: '/api/pm/task', method: 'post', headers: {} },
    })
    const legacy200 = await apiClient
      .post('/api/pm/task', {})
      .then(() => null)
      .catch((e: unknown) => e as Error & { code?: number })
    expect(legacy200?.message).toBe('重复请求，请勿重复提交')
    expect(legacy200?.code).toBe(4009)
  })

  it('后端 503 JSON 依赖不可用错误展示服务端 message，不被改写成后端不可用文案', async () => {
    adapterMock.mockRejectedValueOnce({
      message: 'Request failed with status code 503',
      config: { url: '/api/user/apikey/1/rotate', method: 'post', headers: {} },
      response: {
        status: 503,
        statusText: 'Service Unavailable',
        data: { code: 503, message: '吊销黑名单写入失败，操作未生效' },
        headers: {},
        config: { url: '/api/user/apikey/1/rotate', method: 'post', headers: {} },
      },
    })
    const err = await apiClient
      .post('/api/user/apikey/1/rotate', {})
      .then(() => null)
      .catch((e: unknown) => e as Error & { status?: number; code?: number })
    expect(err?.message).toBe('吊销黑名单写入失败，操作未生效')
    expect(err?.status).toBe(503)
    expect(err?.code).toBe(503)
  })

  it('下载/导出 blob 响应返回真实 HTTP 4xx + JSON 时回填服务端中文文案与业务码', async () => {
    const blob = new Blob([JSON.stringify({ code: 403, message: '无项目权限: pm:attachment:read' })], {
      type: 'application/json',
    })
    adapterMock.mockRejectedValueOnce({
      message: 'Request failed with status code 403',
      config: { url: '/api/pm/attachment/1/download', method: 'get', headers: {}, responseType: 'blob' },
      response: {
        status: 403,
        statusText: 'Forbidden',
        data: blob,
        headers: {},
        config: { url: '/api/pm/attachment/1/download', method: 'get', headers: {}, responseType: 'blob' },
      },
    })

    const err = await apiClient
      .get('/api/pm/attachment/1/download', { responseType: 'blob' })
      .then(() => null)
      .catch((e: unknown) => e as Error & { status?: number; code?: number })

    expect(err?.message).toBe('无项目权限: pm:attachment:read')
    expect(err?.code).toBe(403)
    expect(err?.status).toBe(403)
  })

  it('后端自身 500 JSON 错误展示服务端 message，不被改写成后端不可用文案', async () => {
    adapterMock.mockRejectedValueOnce(backend500JsonError())

    const err = await apiClient
      .get('/api/system/sys-menu/navigation')
      .then(() => null)
      .catch((e: unknown) => e as Error)

    expect(err?.message).toBe('系统内部错误，请稍后重试')
  })

  it('HTTP 401 仍走既有未授权流程（不当作后端不可用）', async () => {
    localStorage.clear()
    adapterMock.mockRejectedValueOnce({
      message: 'Request failed with status code 401',
      config: { url: '/api/system/sys-menu/navigation', method: 'get', headers: {} },
      response: { status: 401, statusText: 'Unauthorized', data: '', headers: {} },
    })

    const err = await apiClient
      .get('/api/system/sys-menu/navigation')
      .then(() => null)
      .catch((e: unknown) => e as Error & { status?: number })

    expect(err).not.toBeNull()
    // 401 走既有流程：status 保留、响应体为空串也不被误判为「后端不可用」纯文本
    expect(err?.status).toBe(401)
    expect(err?.message).not.toBe(BACKEND_UNAVAILABLE_MESSAGE)
  })

  it('「必须先修改密码」业务异常仍被识别，不当成后端不可用', async () => {
    adapterMock.mockResolvedValueOnce({
      data: { code: 400, message: '必须先修改密码（首次登录或密码已过期），完成后方可使用其他功能' },
      status: 200,
      statusText: 'OK',
      headers: {},
      config: { url: '/api/system/sys-menu/navigation', method: 'get', headers: {} },
    })

    const err = await apiClient
      .get('/api/system/sys-menu/navigation')
      .then(() => null)
      .catch((e: unknown) => e as Error)

    expect(err?.message).toContain('必须先修改密码')
  })
})
