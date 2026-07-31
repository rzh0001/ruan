interface LoadingProps {
  text?: string
  size?: 'sm' | 'md' | 'lg'
}

export function Loading({ text = '加载中...', size = 'md' }: LoadingProps) {
  const sizeClasses = {
    sm: 'h-4 w-4',
    md: 'h-6 w-6', 
    lg: 'h-8 w-8'
  }

  return (
    <div className="flex items-center justify-center py-8">
      <div className="flex items-center space-x-2 text-muted-foreground">
        <div className={`animate-spin rounded-full border-b-2 border-primary ${sizeClasses[size]}`}></div>
        <span>{text}</span>
      </div>
    </div>
  )
}

export function PageLoading({ text = '页面加载中...' }: { text?: string }) {
  return (
    <div className="flex items-center justify-center min-h-[400px]">
      <div className="flex items-center space-x-3 text-muted-foreground">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary"></div>
        <span className="text-lg">{text}</span>
      </div>
    </div>
  )
}

export function InlineLoading({ text = '加载中...' }: { text?: string }) {
  return (
    <div className="flex items-center space-x-2 text-muted-foreground">
      <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-primary"></div>
      <span className="text-sm">{text}</span>
    </div>
  )
}

export function ButtonLoading({ text = '加载中...' }: { text?: string }) {
  return (
    <div className="flex items-center space-x-2">
      <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-primary-foreground"></div>
      <span>{text}</span>
    </div>
  )
}