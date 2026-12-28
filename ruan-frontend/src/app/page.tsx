'use client'

import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import { useAuthStore } from '@/stores/auth'
import { resolveLandingPathForApps, useApps } from '@/app-registry/useApps'

export default function Home() {
  const router = useRouter()
  const { token, isAuthenticated, user, mustChangePassword } = useAuthStore()
  const { data: apps = [], isLoading } = useApps()

  useEffect(() => {
    // 检查用户是否已登录；处于「必须先修改密码」状态时停留登录页由强制改密弹窗引导
    if (token && isAuthenticated && user && !mustChangePassword) {
      if (isLoading) return
      let cancelled = false
      void resolveLandingPathForApps(apps, user).then((target) => {
        if (!cancelled) router.replace(target)
      })
      return () => {
        cancelled = true
      }
    } else {
      router.replace('/login')
    }
  }, [token, isAuthenticated, user, mustChangePassword, apps, isLoading, router])

  // 显示加载状态
  return (
    <div className="flex items-center justify-center min-h-screen">
      <div className="text-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary mx-auto"></div>
        <p className="mt-2 text-muted-foreground">正在跳转...</p>
      </div>
    </div>
  )
}
