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
    console.warn('Failed to parse auth storage:', error)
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
      console.log('🔍 API 响应拦截器 (Blob):', {
        url: response.config?.url,
        contentType: response.headers['content-type'],
        size: response.data instanceof Blob ? response.data.size : 'unknown',
        responseType: response.config?.responseType
      })
      // 对于Blob响应，直接返回原始响应
      return response
    }
    
    // 检查响应数据是否为空或不是对象
    if (!response.data || typeof response.data !== 'object') {
      console.log('🔍 API 响应拦截器 (非JSON):', {
        url: response.config?.url,
        dataType: typeof response.data,
        data: response.data
      })
      return response
    }
    
    // 统一处理JSON响应数据
    const { code, data, message } = response.data
    console.log('🔍 API 响应拦截器:', {
      url: response.config?.url,
      code,
      message,
      data,
      originalResponse: response.data
    })
    
    if (code === 200) {
      return { ...response, data }
    }
    
    // 处理业务层面的401错误（Sa-Token NotLoginException）
    if (code === 401) {
      console.log('🔒 检测到业务层401错误:', message)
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
      console.log('🔒 检测到HTTP层401错误')
      handleUnauthorized()
    }
    
    // 增强错误对象
    interface EnhancedError extends Error {
      code?: number
      status?: number
      response?: unknown
    }
    
    const enhancedError: EnhancedError = new Error(
      error.response?.data?.message || error.message || '网络错误'
    )
    enhancedError.code = error.response?.data?.code
    enhancedError.status = error.response?.status
    enhancedError.response = error.response
    
    console.error('API Error:', {
      url: error.config?.url,
      method: error.config?.method,
      status: error.response?.status,
      message: enhancedError.message,
      data: error.response?.data
    })
    
    return Promise.reject(enhancedError)
  }
)

// 处理未授权的统一函数
function handleUnauthorized() {
  // 避免在登录页面重复处理
  if (isLoginPage()) return
  
  console.log('🔒 检测到401未授权，清除认证信息并跳转登录页')
  handleAuthFailure()
}

export default apiClient