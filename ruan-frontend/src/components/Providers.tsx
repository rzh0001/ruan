'use client'

import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import dynamic from 'next/dynamic'
import { useRouter } from 'next/navigation'
import { Toaster } from 'sonner'
import { useEffect, useState } from 'react'
import { ErrorBoundary } from './ErrorBoundary'
import { ThemeProvider } from './ThemeProvider'
import { ForceChangePasswordDialog } from './ForceChangePasswordDialog'
import { useAuthStore } from '@/stores/auth'
import { resolveRedirectTarget } from '@/utils/auth-utils'
import { AppProvider } from '@/app-registry/AppProvider'
import { fetchLandingPath } from '@/app-registry/useApps'

const ReactQueryDevtools = dynamic(
  () => import('@tanstack/react-query-devtools').then(mod => mod.ReactQueryDevtools),
  { ssr: false }
)

interface ProvidersProps {
  children: React.ReactNode
}

export function Providers({ children }: ProvidersProps) {
  const router = useRouter()
  const mustChangePassword = useAuthStore((state) => state.mustChangePassword)
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated)
  const logout = useAuthStore((state) => state.logout)

  // auth store 配置了 skipHydration：SSR / 首屏客户端渲染都用默认 state，
  // 挂载后再统一 rehydrate，避免持久化状态导致 hydration mismatch。
  useEffect(() => {
    void useAuthStore.persist.rehydrate()
  }, [])

  const [queryClient] = useState(() => new QueryClient({
    defaultOptions: {
      queries: {
        // 统一的缓存配置
        staleTime: 2 * 60 * 1000,        // 2分钟内数据保持新鲜
        gcTime: 10 * 60 * 1000,          // 10分钟后清理未使用的缓存
        refetchOnMount: false,           // 组件挂载时不自动刷新（如果数据仍然新鲜）
        refetchOnWindowFocus: false,     // 窗口聚焦时不重新获取
        refetchOnReconnect: false,       // 网络重连时不自动刷新
        retry: 1,                        // 减少重试次数
        retryDelay: 1000,                // 固定重试延迟
        networkMode: 'online',           // 仅在在线时发送请求
      },
      mutations: {
        retry: 1,
        networkMode: 'online',           // 仅在在线时发送请求
      },
    },
  }))

  /** 强制改密成功后：菜单等此前被拦截的查询需重新拉取，并放行进入原目标页（带上登录时被重定向的 redirect 参数） */
  const handleForcePasswordSuccess = () => {
    void queryClient.invalidateQueries({ queryKey: ['navigation-menu'] })
    void queryClient.invalidateQueries({ queryKey: ['apps'] })
    if (typeof window !== 'undefined' && window.location.pathname.startsWith('/login')) {
      const explicit = resolveRedirectTarget(window.location.search, '')
      const safeExplicit =
        explicit && explicit !== '/login' && !explicit.startsWith('/login?') && !explicit.startsWith('/activate/')
          ? explicit
          : ''
      if (safeExplicit) {
        router.replace(safeExplicit)
        return
      }
      // 未带显式目标时按当前用户可见应用的首个可访问 defaultPath 落地
      void fetchLandingPath(useAuthStore.getState().user).then((target) => {
        router.replace(target)
      })
    }
  }

  /** 强制改密期间退出登录：清理会话后回到登录页 */
  const handleForcePasswordLogout = () => {
    logout()
    router.replace('/login')
  }

  return (
    <ErrorBoundary>
      <ThemeProvider>
        <QueryClientProvider client={queryClient}>
          <AppProvider>{children}</AppProvider>
          <ForceChangePasswordDialog
            open={mustChangePassword && isAuthenticated}
            onSuccess={handleForcePasswordSuccess}
            onLogout={handleForcePasswordLogout}
          />
          <Toaster 
            position="top-center"
            richColors
            closeButton
            duration={3000}
            className="toast-center"
          />
          {process.env.NODE_ENV === 'development' && (
            <ReactQueryDevtools initialIsOpen={false} />
          )}
        </QueryClientProvider>
      </ThemeProvider>
    </ErrorBoundary>
  )
}
