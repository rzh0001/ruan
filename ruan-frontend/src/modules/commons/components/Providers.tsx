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
        // 全局禁用缓存配置
        staleTime: 0,                    // 数据立即过期
        gcTime: 0,                       // 垃圾回收时间为0，立即清理
        refetchOnMount: true,            // 组件挂载时重新获取
        refetchOnWindowFocus: true,      // 窗口聚焦时重新获取
        refetchOnReconnect: true,        // 网络重连时重新获取
        retry: 1,                        // 失败重试1次
        networkMode: 'always',           // 始终发送网络请求
      },
      mutations: {
        retry: 1,
        networkMode: 'always',           // 始终发送网络请求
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