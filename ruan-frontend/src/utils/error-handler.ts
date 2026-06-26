import { toast } from 'sonner'

/**
 * API错误类型
 */
export interface ApiError extends Error {
  code?: number
  status?: number
  response?: {
    status: number
    data?: unknown
  }
}

/**
 * 错误处理工具类
 */
export class ErrorHandler {
  /**
   * 处理API错误
   * @param error 错误对象
   * @param showToast 是否显示toast提示
   * @returns 格式化的错误信息
   */
  static handleApiError(error: unknown, showToast: boolean = true): string {
    let message = '操作失败'
    
    if (error?.response?.status) {
      const status = error.response.status
      const data = error.response.data
      
      switch (status) {
        case 400:
          message = data?.message || '请求参数错误'
          break
        case 401:
          message = '登录已过期，请重新登录'
          // 可以在这里处理登录跳转
          break
        case 403:
          message = '权限不足，无法执行此操作'
          break
        case 404:
          message = '请求的资源不存在'
          break
        case 500:
          message = '服务器内部错误，请稍后重试'
          break
        case 502:
        case 503:
        case 504:
          message = '服务暂时不可用，请稍后重试'
          break
        default:
          message = data?.message || error.message || `请求失败 (${status})`
      }
    } else if (error?.message) {
      message = error.message
    } else if (typeof error === 'string') {
      message = error
    }
    
    if (showToast) {
      toast.error(message)
    }
    
    return message
  }

  /**
   * 处理网络错误
   * @param error 错误对象
   * @param showToast 是否显示toast提示
   * @returns 格式化的错误信息
   */
  static handleNetworkError(error: unknown, showToast: boolean = true): string {
    let message = '网络连接失败'
    
    if (error?.code === 'NETWORK_ERROR' || error?.message?.includes('Network Error')) {
      message = '网络连接失败，请检查网络设置'
    } else if (error?.code === 'TIMEOUT') {
      message = '请求超时，请稍后重试'
    } else {
      message = this.handleApiError(error, false)
    }
    
    if (showToast) {
      toast.error(message)
    }
    
    return message
  }

  /**
   * 处理表单验证错误
   * @param errors 验证错误对象
   * @param showToast 是否显示toast提示
   * @returns 格式化的错误信息
   */
  static handleValidationErrors(errors: Record<string, string[]>, showToast: boolean = true): string {
    const messages = Object.entries(errors)
      .map(([field, fieldErrors]) => `${field}: ${fieldErrors.join(', ')}`)
      .join('; ')
    
    const message = `表单验证失败: ${messages}`
    
    if (showToast) {
      toast.error(message)
    }
    
    return message
  }

  /**
   * 显示成功提示
   * @param message 成功消息
   */
  static showSuccess(message: string) {
    toast.success(message)
  }

  /**
   * 显示警告提示
   * @param message 警告消息
   */
  static showWarning(message: string) {
    toast.warning(message)
  }

  /**
   * 显示信息提示
   * @param message 信息消息
   */
  static showInfo(message: string) {
    toast.info(message)
  }
}

/**
 * 快捷方法
 */
export const errorHandler = ErrorHandler
export const showSuccess = ErrorHandler.showSuccess
export const showWarning = ErrorHandler.showWarning
export const showInfo = ErrorHandler.showInfo