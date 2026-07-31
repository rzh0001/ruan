import { ReactNode } from 'react'
import { Button } from '@/components/ui/button'

interface DataStateProps {
  loading?: boolean
  error?: Error | null
  empty?: boolean
  onRetry?: () => void
  loadingText?: string
  emptyText?: string
  emptyIcon?: ReactNode
  children?: ReactNode
}

/**
 * 数据状态组件
 * 统一处理加载中、错误、空数据等状态的显示
 */
export function DataState({
  loading = false,
  error = null,
  empty = false,
  onRetry,
  loadingText = '加载中...',
  emptyText = '暂无数据',
  emptyIcon,
  children
}: DataStateProps) {
  if (loading) {
    return (
      <div className="flex items-center justify-center py-12">
        <div className="flex items-center space-x-2 text-muted-foreground">
          <div className="animate-spin rounded-full h-5 w-5 border-b-2 border-primary"></div>
          <span>{loadingText}</span>
        </div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center py-12 space-y-4">
        <div className="text-destructive flex items-center space-x-2">
          <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <span className="font-medium">数据加载失败</span>
        </div>
        <div className="text-sm text-muted-foreground text-center max-w-md">
          {error.message}
        </div>
        {onRetry && (
          <Button 
            variant="outline" 
            size="sm"
            onClick={onRetry}
          >
            重新加载
          </Button>
        )}
      </div>
    )
  }

  if (empty) {
    return (
      <div className="flex flex-col items-center justify-center py-12 space-y-3">
        <div className="text-muted-foreground/60">
          {emptyIcon || (
            <svg className="w-12 h-12 mx-auto" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20 13V6a2 2 0 00-2-2H6a2 2 0 00-2 2v7m16 0v5a2 2 0 01-2 2H6a2 2 0 01-2 2v-5m16 0h-2M4 13h2m13-8l-4 4m0 0l-4-4m4 4V3" />
            </svg>
          )}
        </div>
        <div className="text-muted-foreground text-center">
          <div className="font-medium">{emptyText}</div>
        </div>
      </div>
    )
  }

  return <>{children}</>
}

/**
 * 表格数据状态组件
 * 专门用于表格中的数据状态显示
 */
interface TableDataStateProps extends DataStateProps {
  colSpan: number
}

export function TableDataState({
  colSpan,
  loading = false,
  error = null,
  empty = false,
  onRetry,
  loadingText = '查询中...',
  emptyText = '暂无数据',
  children
}: TableDataStateProps) {
  // 如果正在加载，直接显示子内容（数据行），不显示加载状态
  // 加载状态通过外层的遮罩层来显示，避免表格结构变化
  if (loading) {
    return <>{children}</>
  }

  if (error || empty) {
    return (
      <tr>
        <td colSpan={colSpan} className="text-center py-8">
          <DataState
            loading={false}
            error={error}
            empty={empty}
            onRetry={onRetry}
            loadingText={loadingText}
            emptyText={emptyText}
          />
        </td>
      </tr>
    )
  }

  return <>{children}</>
}