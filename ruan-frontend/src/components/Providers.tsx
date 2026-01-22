'use client'

import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { ReactQueryDevtools } from '@tanstack/react-query-devtools'
import { Toaster } from 'sonner'
import { useState } from 'react'
import { ErrorBoundary } from './ErrorBoundary'

interface ProvidersProps {
  children: React.ReactNode
}

export function Providers({ children }: ProvidersProps) {
  const [queryClient] = useState(() => new QueryClient({
    defaultOptions: {
      queries: {
        // 合理的缓存配置
        staleTime: 1 * 60 * 1000,        // 1分钟内数据保持新鲜
        gcTime: 5 * 60 * 1000,           // 5分钟后清理未使用的缓存
        refetchOnMount: true,            // 组件挂载时重新获取
        refetchOnWindowFocus: false,     // 窗口聚焦时不重新获取（避免频繁请求）
        refetchOnReconnect: true,        // 网络重连时重新获取
        retry: 2,                        // 失败重试2次
        retryDelay: attemptIndex => Math.min(1000 * 2 ** attemptIndex, 30000), // 指数退避
        networkMode: 'online',           // 仅在在线时发送请求
      },
      mutations: {
        retry: 1,
        networkMode: 'online',           // 仅在在线时发送请求
      },
    },
  }))

  return (
    <ErrorBoundary>
      <QueryClientProvider client={queryClient}>
        {children}
        {/* Toast 通知组件 */}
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
    </ErrorBoundary>
  )
}