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
  } catch (error) {
    console.warn('Failed to parse auth storage:', error)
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
  
  console.log('🧹 已清除所有认证数据')
}

/**
 * 检查是否在登录页面
 */
export function isLoginPage(): boolean {
  if (typeof window === 'undefined') return false
  return window.location.pathname.includes('/login')
}

/**
 * 跳转到登录页面
 */
export function redirectToLogin(): void {
  if (typeof window === 'undefined') return
  
  // 避免在登录页面重复跳转
  if (isLoginPage()) return
  
  console.log('🔒 跳转到登录页面')
  window.location.href = '/login'
}

/**
 * 处理认证失败的统一逻辑
 */
export function handleAuthFailure(): void {
  clearAuthData()
  redirectToLogin()
}