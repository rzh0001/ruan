'use client'

import { useState, useMemo } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { ScrollArea } from '@/components/ui/scroll-area'
import { Search, X } from 'lucide-react'
import * as LucideIcons from 'lucide-react'

// 常用图标列表
const COMMON_ICONS = [
  'Home', 'User', 'Users', 'Settings', 'Menu', 'FileText', 'Folder',
  'Database', 'Table', 'List', 'Grid', 'Layout', 'Layers', 'Package',
  'Shield', 'Lock', 'Key', 'Bell', 'Mail', 'MessageSquare', 'Phone',
  'Calendar', 'Clock', 'Timer', 'Activity', 'BarChart', 'PieChart',
  'TrendingUp', 'DollarSign', 'CreditCard', 'ShoppingCart', 'Tag',
  'Image', 'File', 'Upload', 'Download', 'Share', 'Link', 'Copy',
  'Edit', 'Trash', 'Plus', 'Minus', 'Check', 'X', 'ChevronRight',
  'Search', 'Filter', 'RefreshCw', 'MoreVertical', 'Eye', 'EyeOff',
  'Star', 'Heart', 'Bookmark', 'Flag', 'MapPin', 'Navigation',
  'Zap', 'Award', 'Gift', 'Briefcase', 'Tool', 'Wrench', 'Code'
]

interface IconPickerProps {
  value?: string
  onChange?: (value: string) => void
  disabled?: boolean
  placeholder?: string
}

export function IconPicker({
  value,
  onChange,
  disabled = false,
  placeholder = '选择图标'
}: IconPickerProps) {
  const [open, setOpen] = useState(false)
  const [searchTerm, setSearchTerm] = useState('')

  // 过滤图标
  const filteredIcons = useMemo(() => {
    if (!searchTerm) return COMMON_ICONS
    
    const term = searchTerm.toLowerCase()
    return COMMON_ICONS.filter(icon => 
      icon.toLowerCase().includes(term)
    )
  }, [searchTerm])

  // 获取图标组件
  const getIconComponent = (iconName: string) => {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const IconComponent = (LucideIcons as any)[iconName] as React.ComponentType<{ className?: string }> | undefined
    return IconComponent ? <IconComponent className="h-5 w-5" /> : null
  }

  // 选择图标
  const handleSelectIcon = (iconName: string) => {
    onChange?.(iconName)
    setOpen(false)
    setSearchTerm('')
  }

  // 清除图标
  const handleClear = (e: React.MouseEvent) => {
    e.stopPropagation()
    onChange?.('')
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className="w-full justify-between group"
          disabled={disabled}
        >
          <div className="flex items-center gap-2">
            {value ? (
              <>
                {getIconComponent(value)}
                <span>{value}</span>
              </>
            ) : (
              <span className="text-muted-foreground">{placeholder}</span>
            )}
          </div>
          {/* 自定义右侧图标区域 */}
          <div className="flex items-center">
            {/* 清空按钮 - 平时隐藏，鼠标悬停显示 */}
            {value && !disabled && (
              <div
                role="button"
                tabIndex={0}
                className="h-4 w-4 p-0 hover:bg-gray-100 opacity-0 group-hover:opacity-100 transition-opacity duration-200 rounded-sm flex items-center justify-center mr-1 cursor-pointer"
                onClick={handleClear}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    handleClear(e as any)
                  }
                }}
              >
                <X className="h-3 w-3 text-gray-400 hover:text-gray-600" />
              </div>
            )}
            {/* 搜索图标 - 始终显示 */}
            <Search className="h-4 w-4 opacity-50" />
          </div>
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-[400px] p-0" align="start">
        <div className="flex flex-col">
          {/* 搜索框 */}
          <div className="p-3 border-b">
            <div className="relative">
              <Search className="absolute left-2 top-1/2 transform -translate-y-1/2 h-4 w-4 text-muted-foreground" />
              <Input
                placeholder="搜索图标..."
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                className="pl-8"
              />
            </div>
          </div>

          {/* 图标网格 */}
          <ScrollArea className="h-[300px]">
            <div className="grid grid-cols-6 gap-2 p-3">
              {filteredIcons.map((iconName) => (
                <Button
                  key={iconName}
                  variant={value === iconName ? 'default' : 'ghost'}
                  size="sm"
                  className="h-12 w-full flex flex-col items-center justify-center gap-1 p-1"
                  onClick={() => handleSelectIcon(iconName)}
                  title={iconName}
                >
                  {getIconComponent(iconName)}
                  <span className="text-[10px] truncate w-full text-center">
                    {iconName}
                  </span>
                </Button>
              ))}
            </div>
            
            {filteredIcons.length === 0 && (
              <div className="text-center py-6 text-sm text-muted-foreground">
                未找到匹配的图标
              </div>
            )}
          </ScrollArea>

          {/* 底部提示 */}
          <div className="p-3 border-t text-xs text-muted-foreground">
            共 {filteredIcons.length} 个图标
          </div>
        </div>
      </PopoverContent>
    </Popover>
  )
}