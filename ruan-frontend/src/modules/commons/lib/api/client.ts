import axios from 'axios'
import { errorHandler } from '../../utils/error-handler'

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
    // 统一处理响应数据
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
    
    // 创建错误对象，包含更多信息
    const error = new Error(message || '请求失败') as any
    error.code = code
    error.response = response
    throw error
  },
  (error) => {
    // 统一处理错误，但不显示toast（由具体的hook或组件处理）
    if (error.response?.status === 401) {
      // 清除本地存储的认证信息
      if (typeof window !== 'undefined') {
        localStorage.removeItem('token')
        localStorage.removeItem('user')
        // 跳转到登录页
        window.location.href = '/login'
      }
    }
    
    // 增强错误对象
    interface EnhancedError extends Error {
      code?: number
      status?: number
      response?: any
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

export default apiClient