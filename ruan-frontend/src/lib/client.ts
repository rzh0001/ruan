import axios from 'axios'
import { handleAuthFailure, isLoginPage } from '../utils/auth-utils'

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
  } catch (error) {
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
    
    // 添加无缓存参数，确保每次请求都是唯一的
    const timestamp = Date.now()
    const random = Math.random()
    
    if (config.method === 'get') {
      config.params = {
        ...config.params,
        _t: timestamp,
        _r: random,
      }
    }
    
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

    // 创建错误对象，包含更多信息
    const error = new Error(message || '请求失败') as Error & { code?: number; response?: unknown }
    error.code = code
    error.response = response
    throw error
  },
  (error) => {
    // 处理HTTP层面的401错误
    if (error.response?.status === 401) {
      handleUnauthorized()
    }
    
    // 尝试从 Blob 响应体中提取文本内容
    const extractBlobMessage = async (data: unknown): Promise<string | null> => {
      if (data instanceof Blob && data.type.includes('json')) {
        try {
          const text = await data.text()
          const parsed = JSON.parse(text)
          return parsed.message || parsed.msg || null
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
    
    // 优先从 response.data 中提取消息；如果是 Blob 则尝试解析
    let errorMessage = error.response?.data?.message || error.message
    if (!errorMessage && error.response?.data instanceof Blob) {
      // 同步 fallback：先标记，异步解析在下面单独处理
      errorMessage = '网络错误'
    }
    
    const enhancedError: EnhancedError = new Error(
      errorMessage || '网络错误'
    )
    enhancedError.code = error.response?.data?.code
    enhancedError.status = error.response?.status
    enhancedError.response = error.response
    
    // 异步解析 Blob 中的详细错误信息（不阻塞 await）
    if (error.response?.data instanceof Blob) {
      extractBlobMessage(error.response.data).then((blobMsg) => {
        if (blobMsg) {
          console.warn('API Error (extracted from blob):', blobMsg)
        }
      })
    }
    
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
  }
)

// 处理未授权的统一函数
function handleUnauthorized() {
  // 避免在登录页面重复处理
  if (isLoginPage()) return
  
  handleAuthFailure()
}

export default apiClient