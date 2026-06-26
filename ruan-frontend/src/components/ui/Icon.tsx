import { memo } from 'react'
import * as LucideIcons from 'lucide-react'
import { cn } from '@/lib/utils'

export interface IconBaseProps {
  size?: number
  className?: string
  strokeWidth?: number
}

export interface IconProps extends IconBaseProps {
  name?: string
}

/**
 * 通用图标组件
 * 支持 Lucide React 图标库
 */
export const Icon = memo<IconProps>(({ 
  name, 
  size = 16, 
  className,
  strokeWidth = 2
}) => {
  // 如果没有图标名称，返回默认图标
  if (!name) {
    const DefaultIcon = LucideIcons.HelpCircle
    return (
      <DefaultIcon 
        size={size} 
        strokeWidth={strokeWidth}
        className={cn("text-muted-foreground", className)} 
      />
    )
  }

  // 获取图标组件
  const IconComponent = LucideIcons[name as keyof typeof LucideIcons] as React.ComponentType<IconBaseProps> | undefined
  
  // 如果图标不存在，返回默认图标
  if (!IconComponent) {
    const DefaultIcon = LucideIcons.HelpCircle
    return (
      <DefaultIcon 
        size={size} 
        strokeWidth={strokeWidth}
        className={cn("text-muted-foreground", className)} 
      />
    )
  }

  return (
    <IconComponent 
      size={size} 
      strokeWidth={strokeWidth}
      className={className}
    />
  )
})

Icon.displayName = 'Icon'

/**
 * 图标预览组件 - 用于显示图标和名称
 */
export interface IconPreviewProps extends IconProps {
  showName?: boolean
  direction?: 'horizontal' | 'vertical'
}

export const IconPreview = memo<IconPreviewProps>(({
  name,
  size = 16,
  className,
  strokeWidth,
  showName = false,
  direction = 'horizontal'
}) => {
  const isVertical = direction === 'vertical'
  
  return (
    <div className={cn(
      "flex items-center gap-2",
      isVertical && "flex-col gap-1",
      className
    )}>
      <Icon 
        name={name} 
        size={size} 
        strokeWidth={strokeWidth}
      />
      {showName && name && (
        <span className={cn(
          "text-sm text-muted-foreground",
          isVertical && "text-xs text-center"
        )}>
          {name}
        </span>
      )}
    </div>
  )
})

IconPreview.displayName = 'IconPreview'

/**
 * 获取所有可用的图标名称
 */
export const getAvailableIcons = (): string[] => {
  return Object.keys(LucideIcons).filter(
    (name) => 
      name !== 'createLucideIcon' && 
      name !== 'default' &&
      typeof LucideIcons[name as keyof typeof LucideIcons] === 'function'
  )
}

/**
 * 检查图标是否存在
 */
export const isIconExists = (iconName: string): boolean => {
  return iconName in LucideIcons && 
         typeof LucideIcons[iconName as keyof typeof LucideIcons] === 'function'
}