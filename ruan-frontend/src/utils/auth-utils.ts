/**
 * 认证相关工具函数
 */

/**
 * 检查token是否存在
 */
export function hasToken(): boolean {
  if (typeof window === 'undefined') return false
  
  const token = localStorage.getItem('token')
  return !!token && token.trim() !== ''
}

/**
 * 获取token
 */
export function getToken(): string | null {
  if (typeof window === 'undefined') return null
  
  // 优先从 localStorage 获取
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

/**
 * 清除所有认证信息
 */
export function clearAuthData(): void {
  if (typeof window === 'undefined') return
  
  // 清除localStorage
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  localStorage.removeItem('auth-storage')
  
  // 清除可能的cookie
  document.cookie = 'token=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
}

/**
 * 检查是否在登录页面
 */
export function isLoginPage(): boolean {
  if (typeof window === 'undefined') return false
  return window.location.pathname.includes('/login')
}

/**
 * 规范化登录后的 redirect 目标，防止开放重定向。
 *
 * 只接受站内路径：必须以单个 `/` 开头，且不能是 `//`、`/\` 及其它协议相对/绝对地址
 * （`//evil.com`、`/\evil.com`、`https://evil.com`、`javascript:` 等一律回退默认页）。
 */
export function sanitizeRedirectPath(raw: string | null | undefined, fallback = '/dashboard'): string {
  if (typeof raw !== 'string') return fallback
  const trimmed = raw.trim()
  if (!trimmed) return fallback
  if (!trimmed.startsWith('/') || trimmed.startsWith('//') || trimmed.startsWith('/\\')) {
    return fallback
  }
  // 拒绝路径内部包含控制字符（\r \n \t \0 等）的输入，避免响应头/日志注入
  if (/[\u0000-\u001f\u007f]/.test(raw)) return fallback
  return trimmed
}

/**
 * 从当前地址栏的 `?redirect=` 解析站内跳转目标（登录页 / 强制改密成功后共用）。
 * 没有或不安全时回退到 `/dashboard`。
 */
export function resolveRedirectTarget(search: string | null | undefined, fallback = '/dashboard'): string {
  if (typeof search !== 'string' || !search) return fallback
  const redirect = new URLSearchParams(search).get('redirect')
  return sanitizeRedirectPath(redirect, fallback)
}

/**
 * 跳转到登录页面
 */
export function redirectToLogin(): void {
  if (typeof window === 'undefined') return
  
  // 避免在登录页面重复跳转
  if (isLoginPage()) return
  
  window.location.href = '/login'
}

/** 401 时同步内存会话的回调（由 auth store 注册，避免 utils 反向依赖 store） */
let authFailureHandler: (() => void) | null = null

export function setAuthFailureHandler(handler: () => void): void {
  authFailureHandler = handler
}

/**
 * 处理认证失败的统一逻辑：清理持久化数据 + 内存会话，并跳转登录。
 * 后端会话已失效，这里不再重复调用登出接口。
 */
export function handleAuthFailure(): void {
  clearAuthData()
  authFailureHandler?.()
  redirectToLogin()
}

/**
 * 判断业务错误是否属于「必须先修改密码」拦截（MustChangePasswordInterceptor）。
 * 后端抛 BusinessException("必须先修改密码（首次登录或密码已过期），完成后方可使用其他功能")，
 * 前端据此引导改密，而不是把错误抛给页面显示「菜单加载失败」等死路。
 */
export function isMustChangePasswordError(message?: string | null, code?: number | string | null): boolean {
  if (code === 'MUST_CHANGE_PASSWORD') return true
  return typeof message === 'string' && message.includes('必须先修改密码')
}

/** 命中「必须先修改密码」拦截时同步内存会话的回调（由 auth store 注册，避免 utils 反向依赖 store） */
let mustChangePasswordHandler: (() => void) | null = null

export function setMustChangePasswordHandler(handler: () => void): void {
  mustChangePasswordHandler = handler
}

/** 命中「必须先修改密码」拦截：标记会话进入强制改密状态（全局弹窗随即展示） */
export function handleMustChangePassword(): void {
  mustChangePasswordHandler?.()
}