'use client'

import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import { useAuthStore } from '@/modules/commons/stores/auth'

export default function Home() {
  const router = useRouter()
  const { token, isAuthenticated, user } = useAuthStore()

  useEffect(() => {
    // 检查用户是否已登录
    if (token && isAuthenticated && user) {
      console.log('✅ 用户已登录，跳转到首页')
      router.replace('/dashboard')
    } else {
      console.log('🔒 用户未登录，跳转到登录页')
      router.replace('/login')
    }
  }, [token, isAuthenticated, user, router])

  // 显示加载状态
  return (
    <div className="flex items-center justify-center min-h-screen">
      <div className="text-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto"></div>
        <p className="mt-2 text-gray-600">正在跳转...</p>
      </div>
    </div>
  )
}