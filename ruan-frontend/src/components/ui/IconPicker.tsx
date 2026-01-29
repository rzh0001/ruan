import { useState, useMemo } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Button } from '@/components/ui/button'
import { ScrollArea } from '@/components/ui/scroll-area'
import { Badge } from '@/components/ui/badge'
import * as LucideIcons from 'lucide-react'

interface IconPickerProps {
  value?: string
  onChange?: (icon: string) => void
  open?: boolean
  onOpenChange?: (open: boolean) => void
}

// Lucide 图标列表（排除非图标组件）
const lucideIconNames = Object.keys(LucideIcons).filter(
  (name) => 
    name !== 'createLucideIcon' && 
    name !== 'default' &&
    typeof LucideIcons[name as keyof typeof LucideIcons] === 'function'
)

// 常用图标分类
const iconCategories = {
  common: ['Home', 'User', 'Users', 'Settings', 'Menu', 'Search', 'Plus', 'Edit', 'Trash2', 'Eye', 'EyeOff'],
  navigation: ['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'ChevronLeft', 'ChevronRight', 'ChevronUp', 'ChevronDown'],
  actions: ['Save', 'Download', 'Upload', 'Copy', 'Cut', 'Paste', 'Undo', 'Redo', 'Refresh'],
  files: ['File', 'FileText', 'Folder', 'FolderOpen', 'Image', 'Video', 'Music'],
  communication: ['Mail', 'Phone', 'MessageCircle', 'Send', 'Bell', 'BellOff'],
  business: ['Calendar', 'Clock', 'DollarSign', 'CreditCard', 'ShoppingCart', 'Package', 'Truck'],
  system: ['Database', 'Server', 'Cpu', 'HardDrive', 'Wifi', 'WifiOff', 'Lock', 'Unlock'],
  social: ['Heart', 'Star', 'Share', 'ThumbsUp', 'ThumbsDown', 'Bookmark'],
}

export const IconPicker: React.FC<IconPickerProps> = ({
  value,
  onChange,
  open,
  onOpenChange
}) => {
  const [search, setSearch] = useState('')
  const [activeCategory, setActiveCategory] = useState<string>('all')

  // 过滤图标
  const filteredIcons = useMemo(() => {
    let icons = lucideIconNames

    // 按分类过滤
    if (activeCategory !== 'all') {
      const categoryIcons = iconCategories[activeCategory as keyof typeof iconCategories]
      icons = icons.filter(name => categoryIcons.includes(name))
    }

    // 按搜索关键词过滤
    if (search) {
      icons = icons.filter(name => 
        name.toLowerCase().includes(search.toLowerCase())
      )
    }

    return icons
  }, [search, activeCategory])

  const handleIconSelect = (iconName: string) => {
    onChange?.(iconName)
    onOpenChange?.(false)
  }

  const renderIcon = (iconName: string) => {
    const IconComponent = LucideIcons[iconName as keyof typeof LucideIcons] as React.ComponentType<any>
    
    if (!IconComponent) return null

    return (
      <Button
        key={iconName}
        variant={value === iconName ? "default" : "ghost"}
        size="sm"
        className="h-16 w-16 flex flex-col gap-1 p-2"
        onClick={() => handleIconSelect(iconName)}
      >
        <IconComponent size={20} />
        <span className="text-xs truncate w-full">{iconName}</span>
      </Button>
    )
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-4xl max-h-[80vh] flex flex-col">
        <DialogHeader>
          <DialogTitle>选择图标</DialogTitle>
        </DialogHeader>
        
        <div className="space-y-4 flex-1 flex flex-col min-h-0">
          {/* 搜索框 */}
          <Input
            placeholder="搜索图标..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          
          {/* 分类标签 */}
          <div className="flex flex-wrap gap-2">
            <Badge 
              variant={activeCategory === 'all' ? 'default' : 'secondary'}
              className="cursor-pointer"
              onClick={() => setActiveCategory('all')}
            >
              全部 ({lucideIconNames.length})
            </Badge>
            {Object.entries(iconCategories).map(([category, icons]) => (
              <Badge
                key={category}
                variant={activeCategory === category ? 'default' : 'secondary'}
                className="cursor-pointer"
                onClick={() => setActiveCategory(category)}
              >
                {category} ({icons.length})
              </Badge>
            ))}
          </div>

          {/* 图标网格 */}
          <ScrollArea className="flex-1">
            <div className="grid grid-cols-8 gap-2 p-2">
              {filteredIcons.map(renderIcon)}
            </div>
            
            {filteredIcons.length === 0 && (
              <div className="text-center py-8 text-muted-foreground">
                没有找到匹配的图标
              </div>
            )}
          </ScrollArea>

          {/* 统计信息 */}
          <div className="text-sm text-muted-foreground text-center">
            显示 {filteredIcons.length} 个图标
            {value && (
              <span className="ml-4">
                当前选择: <Badge variant="outline">{value}</Badge>
              </span>
            )}
          </div>
        </div>
      </DialogContent>
    </Dialog>
  )
}