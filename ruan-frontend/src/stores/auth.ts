import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { LoginAccount, LoginRes } from '../types/auth'

interface AuthState {
  token: string | null
  user: LoginAccount | null
  isAuthenticated: boolean
  login: (loginRes: LoginRes) => void
  logout: () => void
  updateUser: (user: Partial<LoginAccount>) => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      user: null,
      isAuthenticated: false,
      
      login: (loginRes: LoginRes) => {
        set({
          token: loginRes.accessToken,
          user: loginRes.account,
          isAuthenticated: true,
        })
        
        // 同时存储到 localStorage（用于 API 客户端）
        if (typeof window !== 'undefined') {
          localStorage.setItem('token', loginRes.accessToken)
          localStorage.setItem('user', JSON.stringify(loginRes.account))
          
          // 设置cookie（用于中间件检查）
          // 设置30天过期，与后端Sa-Token配置保持一致
          const expires = new Date()
          expires.setTime(expires.getTime() + (30 * 24 * 60 * 60 * 1000)) // 30天
          document.cookie = `token=${loginRes.accessToken}; expires=${expires.toUTCString()}; path=/; SameSite=Lax`
        }
      },
      
      logout: () => {
        set({
          token: null,
          user: null,
          isAuthenticated: false,
        })
        
        // 清除 localStorage 和其他存储
        if (typeof window !== 'undefined') {
          localStorage.removeItem('token')
          localStorage.removeItem('user')
          localStorage.removeItem('auth-storage')
          
          // 清除可能的cookie
          document.cookie = 'token=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
        }
      },
      
      updateUser: (userData: Partial<LoginAccount>) => {
        const currentUser = get().user
        if (currentUser) {
          const updatedUser = { ...currentUser, ...userData }
          set({ user: updatedUser })
          
          // 更新 localStorage
          if (typeof window !== 'undefined') {
            localStorage.setItem('user', JSON.stringify(updatedUser))
          }
        }
      },
    }),
    {
      name: 'auth-storage',
      partialize: (state) => ({
        token: state.token,
        user: state.user,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
)