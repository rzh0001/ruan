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
        }
      },
      
      logout: () => {
        set({
          token: null,
          user: null,
          isAuthenticated: false,
        })
        
        // 清除 localStorage
        if (typeof window !== 'undefined') {
          localStorage.removeItem('token')
          localStorage.removeItem('user')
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