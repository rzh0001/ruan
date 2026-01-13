'use client'

import { useEffect } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { LoginForm } from '@/modules/commons/components/LoginForm'
import { useAuthStore } from '@/modules/commons/stores/auth'

export default function LoginPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const { token, isAuthenticated, user } = useAuthStore()

  // 如果用户已登录，自动跳转
  useEffect(() => {
    if (token && isAuthenticated && user) {
      const redirectTo = searchParams.get('redirect') || '/dashboard'
      console.log('✅ 用户已登录，跳转到:', redirectTo)
      router.replace(redirectTo)
    }
  }, [token, isAuthenticated, user, router, searchParams])

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8">
        <div>
          <h2 className="mt-6 text-center text-3xl font-extrabold text-gray-900">
            登录到 Ruan 系统
          </h2>
          <p className="mt-2 text-center text-sm text-gray-600">
            请输入您的账户信息
          </p>
        </div>
        <LoginForm />
      </div>
    </div>
  )
}