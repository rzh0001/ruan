'use client'

import { useEffect, Suspense } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import dynamic from 'next/dynamic'
import { useAuthStore } from '@/stores/auth'
import { resolveRedirectTarget } from '@/utils/auth-utils'
import { fetchLandingPath } from '@/app-registry/useApps'

const LoginForm = dynamic(() => import('@/components/LoginForm').then(mod => mod.LoginForm), { ssr: false })

function LoginPageContent() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const { token, isAuthenticated, user, mustChangePassword } = useAuthStore()

  // 如果用户已登录，自动跳转；但处于「必须先修改密码」状态时停留登录页，
  // 由全局 ForceChangePasswordDialog 引导改密，改密成功后再放行跳转。
  useEffect(() => {
    if (token && isAuthenticated && user && !mustChangePassword) {
      const explicit = resolveRedirectTarget(searchParams.toString(), '')
      if (explicit && explicit !== '/login' && !explicit.startsWith('/login?') && !explicit.startsWith('/activate/')) {
        router.replace(explicit)
        return
      }
      let active = true
      void fetchLandingPath(user).then((target) => {
        if (active) router.replace(target)
      })
      return () => {
        active = false
      }
    }
  }, [token, isAuthenticated, user, mustChangePassword, router, searchParams])

  return (
    <div className="min-h-screen flex items-center justify-center bg-muted/50 py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8">
        <div>
          <h2 className="mt-6 text-center text-3xl font-extrabold text-foreground">
            登录到 Ruan 系统
          </h2>
          <p className="mt-2 text-center text-sm text-muted-foreground">
            请输入您的账户信息
          </p>
        </div>
        <LoginForm />
      </div>
    </div>
  )
}

export default function LoginPage() {
  return (
    <Suspense fallback={
      <div className="min-h-screen flex items-center justify-center bg-muted/50">
        <div className="text-center">
          <div className="animate-spin rounded-full h-32 w-32 border-b-2 border-primary"></div>
          <p className="mt-4 text-muted-foreground">加载中...</p>
        </div>
      </div>
    }>
      <LoginPageContent />
    </Suspense>
  )
}
