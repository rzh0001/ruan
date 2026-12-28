import axios from 'axios'
import { handleAuthFailure, handleMustChangePassword, isLoginPage, isMustChangePasswordError } from '../utils/auth-utils'

/** NEXT_PUBLIC_API_URL 未配置时的后端默认地址（与 next.config.ts 的 /api 代理兜底值一致） */
export const DEFAULT_BACKEND_ORIGIN = 'http://localhost:8000'

/** 运行时实际使用的后端地址（经 NEXT_PUBLIC_* 在构建时内联，客户端可用） */
export const BACKEND_ORIGIN = process.env.NEXT_PUBLIC_API_URL?.trim() || DEFAULT_BACKEND_ORIGIN

/** 后端不可用的统一中文文案（不含地址，用于需要稳定文案的场景） */
export const BACKEND_UNAVAILABLE_HINT = '请确认后端服务已启动'

/**
 * 后端不可用的统一中文提示。
 * 地址从 NEXT_PUBLIC_API_URL 派生，不写死 localhost:8000，配置了远程地址时会提示实际目标。
 */
export const BACKEND_UNAVAILABLE_MESSAGE =
  `后端服务不可用，${BACKEND_UNAVAILABLE_HINT}（${BACKEND_ORIGIN}）`

/** axios 取消请求的错误码：用户主动取消/组件卸载导致，不是后端不可用 */
const CANCELED_ERROR_CODE = 'ERR_CANCELED'
/** axios 超时错误码：请求已发出但长时间无响应，视为后端不可用 */
const TIMEOUT_ERROR_CODE = 'ECONNABORTED'

/**
 * 判断错误是否属于「后端服务不可用」：命中后给出明确中文提示，而不是 axios 的英文报错。
 *
 * 1. 无 error.response 且错误码为 ERR_NETWORK / ECONNABORTED：网络层失败（ECONNREFUSED /
 *    Network Error / 超时），请求未到达服务端；
 * 2. 无 error.response 且没有错误码（如非 axios 抛出的网络错误）：沿用「网络层失败」判定；
 * 3. 无 error.response 但错误码是 ERR_CANCELED / ERR_BAD_REQUEST 等其它明确错误码：
 *    不是后端不可用（例如请求取消），不标记；
 * 4. HTTP 5xx（500/502/503/504 等）且响应体不是后端 JSON（是字符串，如 Next.js 代理的
 *    Internal Server Error、网关/Ingress 的 502 Bad Gateway / 503 Service Unavailable /
 *    504 Gateway Timeout 纯文本或 HTML 错误页）：代理或网关无法拿到后端响应，视为后端不可用。
 *    后端自身返回的错误统一是 JSON 包装（带 code 字段），不会被误判。
 */
export function isBackendUnavailableError(error: unknown): boolean {
  if (!error || typeof error !== 'object') return false
  const err = error as {
    code?: unknown
    response?: { status?: number; data?: unknown }
  }
  // 网络层失败：axios 不会给出 response
  if (!err.response) {
    if (err.code === CANCELED_ERROR_CODE) return false
    if (typeof err.code === 'string' && err.code.length > 0) {
      return err.code === 'ERR_NETWORK' || err.code === TIMEOUT_ERROR_CODE
    }
    // 没有错误码的「无 response」错误（非 axios 抛出的网络异常）仍按网络层失败处理
    return true
  }
  // 代理/网关失败：HTTP 5xx 且响应体是字符串（或空），不是后端统一 JSON 包装
  return isGatewayFailureResponse(err.response.status, err.response.data)
}

/** HTTP 状态码是否属于 5xx（含 500/502/503/504 等所有服务端/网关错误） */
function isServerErrorStatus(status: unknown): boolean {
  return typeof status === 'number' && status >= 500 && status <= 599
}

/**
 * 代理/网关无法连到后端时返回的特征：HTTP 5xx 且响应体是字符串（纯文本 / HTML / 空串）。
 * 后端业务错误一律是 JSON 对象（带 code 字段），因此字符串响应体只可能来自代理或网关。
 */
function isGatewayFailureResponse(status: unknown, data: unknown): boolean {
  return isServerErrorStatus(status) && typeof data === 'string'
}

// 创建 axios 实例
export const apiClient = axios.create({
  // 使用相对路径，通过Next.js代理解决跨域问题
  baseURL: '',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
    // 全局禁用缓存的Headers
    'Cache-Control': 'no-cache, no-store, must-revalidate',
    'Pragma': 'no-cache',
    'Expires': '0',
  },
})

// 获取 token 的函数
const getToken = () => {
  if (typeof window === 'undefined') return null
  
  // 优先从 localStorage 获取（最新的）
  const token = localStorage.getItem('token')
  if (token) return token
  
  // 备用：从 zustand persist 存储获取
  try {
    const authStorage = localStorage.getItem('auth-storage')
    if (authStorage) {
      const parsed = JSON.parse(authStorage)
      return parsed.state?.token || null
    }
  } catch {
    // 解析失败，忽略
  }
  
  return null
}

// 请求拦截器
apiClient.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      // Sa-Token 支持多种方式获取 token
      config.headers.Authorization = `Bearer ${token}`  // 标准 Bearer 格式
      config.headers.token = token                      // Sa-Token 默认格式
    }
    
    // 不添加随机参数：随机 _t/_r 会让每次 GET URL 都不同，彻底绕过 CDN/浏览器/网关缓存。
    // 需要强制刷新时，由调用方显式传 cache-busting 参数或使用 POST。
    return config
  },
  (error) => {
    console.error('Request interceptor error:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
apiClient.interceptors.response.use(
  (response) => {
    // 检查响应类型，如果是Blob或者请求配置中指定了responseType为blob，直接返回
    if (response.data instanceof Blob || response.config?.responseType === 'blob') {
      return response
    }
    
    // 检查响应数据是否为空或不是对象
    if (!response.data || typeof response.data !== 'object') {
      return response
    }
    
    // 统一处理JSON响应数据
    const { code, data, message } = response.data
    
    if (code === 200) {
      return { ...response, data }
    }
    
    // 处理业务层面的401错误（Sa-Token NotLoginException）
    if (code === 401) {
      handleUnauthorized()
      const error = new Error(message || '登录已过期，请重新登录') as Error & { code?: number; response?: unknown }
      error.code = code
      error.response = response
      throw error
    }

    // 「必须先修改密码」拦截（MustChangePasswordInterceptor）：引导改密，不当作普通业务错误
    if (isMustChangePasswordError(message, code)) {
      handleMustChangePassword()
    }

    // 创建错误对象，包含更多信息
    const error = new Error(message || '请求失败') as Error & { code?: number; response?: unknown }
    error.code = code
    error.response = response
    throw error
  },
  (async (error) => {
    // 「后端服务不可用」统一识别：网络层失败（ERR_NETWORK / ECONNABORTED）或代理/网关 5xx 非 JSON 返回（500/502/503/504 等）。
    // 请求取消（ERR_CANCELED）不算不可用，直接走下方原有错误流程。
    // 命中后给出明确中文提示，并保留原始 error 供 console 调试；其余错误（业务 JSON、401/强制改密等）走既有流程。
    if (isBackendUnavailableError(error)) {
      const originalUrl = error?.config?.url
      const originalMethod = error?.config?.method
      console.error(
        'Backend unavailable:',
        {
          url: originalUrl,
          method: originalMethod,
          status: error?.response?.status,
          message: error?.message,
        },
        error
      )

      const unavailableError = new Error(BACKEND_UNAVAILABLE_MESSAGE) as Error & {
        code?: number | string
        status?: number
        response?: unknown
        cause?: unknown
        originalError?: unknown
        isBackendUnavailable?: boolean
      }
      unavailableError.isBackendUnavailable = true
      unavailableError.status = error?.response?.status
      unavailableError.response = error?.response
      unavailableError.cause = error
      unavailableError.originalError = error
      return Promise.reject(unavailableError)
    }

    // 处理HTTP层面的401错误
    if (error.response?.status === 401) {
      handleUnauthorized()
    }

    // HTTP 非 2xx 的「必须先修改密码」拦截（如 400 + BusinessException）同样引导改密
    const httpBusinessMessage = error.response?.data?.message
    const httpBusinessCode = error.response?.data?.code
    if (isMustChangePasswordError(httpBusinessMessage, httpBusinessCode)) {
      handleMustChangePassword()
    }
    
    // 从 Blob 响应体中提取后端统一 JSON 错误（下载/导出接口使用 responseType: 'blob'，
    // 后端返回真实 HTTP 4xx/5xx + JSON 时 axios 会把响应体作为 Blob 放在 error.response.data）
    const readBlobText = (blob: Blob): Promise<string> => {
      if (typeof blob.text === 'function') return blob.text()
      // jsdom 等环境未实现 Blob.prototype.text，用 FileReader 兜底
      return new Promise((resolve, reject) => {
        const reader = new FileReader()
        reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '')
        reader.onerror = () => reject(reader.error)
        reader.readAsText(blob)
      })
    }
    const extractBlobMessage = async (data: unknown): Promise<{ message?: string; code?: number } | null> => {
      if (data instanceof Blob && data.type.includes('json')) {
        try {
          const parsed = JSON.parse(await readBlobText(data)) as { message?: string; msg?: string; code?: number }
          return { message: parsed.message || parsed.msg, code: parsed.code }
        } catch {
          return null
        }
      }
      return null
    }
    
    // 增强错误对象
    interface EnhancedError extends Error {
      code?: number
      status?: number
      response?: unknown
    }
    
    const blobError = error.response?.data instanceof Blob
      ? await extractBlobMessage(error.response.data)
      : null
    // 优先从 response.data 中提取消息；如果是 Blob 则回填解析出的后端中文文案
    let errorMessage = blobError?.message || error.response?.data?.message || error.message
    // HTTP 500 但响应体是纯文本（如网关返回的 "Internal Server Error"，或后端未走 JSON 统一包装）：
    // 不再展示 axios 英文 "Request failed with status code 500"
    if (error.response?.status === 500 && typeof error.response?.data === 'string' && error.response.data.trim()) {
      errorMessage = `服务端异常：${error.response.data.trim().slice(0, 200)}`
    }
    if (!errorMessage && error.response?.data instanceof Blob) {
      // 同步 fallback：先标记，异步解析在下面单独处理
      errorMessage = '网络错误'
    }
    
    const enhancedError: EnhancedError = new Error(
      errorMessage || '网络错误'
    )
    enhancedError.code = blobError?.code ?? error.response?.data?.code
    enhancedError.status = error.response?.status
    enhancedError.response = error.response
    
    // 只记录有值的属性，避免输出空对象
    const logInfo: Record<string, unknown> = {}
    if (error.config?.url) logInfo.url = error.config.url
    if (error.config?.method) logInfo.method = error.config.method
    if (error.response?.status) logInfo.status = error.response.status
    if (enhancedError.message) logInfo.message = enhancedError.message
    if (error.response?.data && !(error.response.data instanceof Blob)) logInfo.data = error.response.data
    
    if (Object.keys(logInfo).length > 0) {
      console.error('API Error:', logInfo)
    } else {
      // 实在提取不到信息时，打印原始 error 以便调试
      console.error('API Error (raw):', error)
    }
    
    return Promise.reject(enhancedError)
  })
)

// 处理未授权的统一函数
function handleUnauthorized() {
  // 避免在登录页面重复处理
  if (isLoginPage()) return
  
  handleAuthFailure()
}

export default apiClient
