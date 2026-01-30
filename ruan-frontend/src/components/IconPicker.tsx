'use client'

import { useState, useMemo } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { ScrollArea } from '@/components/ui/scroll-area'
import { Search, X } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import * as LucideIcons from 'lucide-react'

// 获取所有可用的 Lucide 图标
const getAllLucideIcons = (): string[] => {
  return Object.keys(LucideIcons).filter(
    (name) => 
      name !== 'createLucideIcon' && 
      name !== 'default' &&
      typeof LucideIcons[name as keyof typeof LucideIcons] === 'function'
  )
}

// 图标分类
const ICON_CATEGORIES = {
  common: {
    name: '常用',
    icons: [
      'Home', 'User', 'Users', 'Settings', 'Menu', 'FileText', 'Folder',
      'Database', 'Table', 'List', 'Grid', 'Layout', 'Search', 'Plus',
      'Edit', 'Trash', 'Eye', 'EyeOff', 'Check', 'X', 'Save', 'Download'
    ]
  },
  navigation: {
    name: '导航',
    icons: [
      'ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'ChevronLeft', 
      'ChevronRight', 'ChevronUp', 'ChevronDown', 'ChevronsLeft', 'ChevronsRight',
      'CornerDownLeft', 'CornerDownRight', 'CornerUpLeft', 'CornerUpRight',
      'Navigation', 'Navigation2', 'MapPin', 'Compass', 'Move', 'MousePointer'
    ]
  },
  actions: {
    name: '操作',
    icons: [
      'Plus', 'Minus', 'Edit', 'Edit2', 'Edit3', 'Trash', 'Trash2', 'Save',
      'Copy', 'Cut', 'Paste', 'Scissors', 'Undo', 'Redo', 'RotateCcw', 'RotateCw',
      'RefreshCw', 'RefreshCcw', 'Repeat', 'Shuffle', 'SkipBack', 'SkipForward'
    ]
  },
  files: {
    name: '文件',
    icons: [
      'File', 'FileText', 'FileImage', 'FileVideo', 'FileAudio', 'FilePlus',
      'FileMinus', 'FileEdit', 'FileCheck', 'FileX', 'Folder', 'FolderOpen',
      'FolderPlus', 'Archive', 'Package', 'Package2', 'PackageOpen'
    ]
  },
  communication: {
    name: '通讯',
    icons: [
      'Mail', 'Send', 'MessageCircle', 'MessageSquare', 'Phone', 'PhoneCall',
      'PhoneIncoming', 'PhoneOutgoing', 'Video', 'VideoOff', 'Mic', 'MicOff',
      'Bell', 'BellOff', 'BellRing', 'Megaphone', 'Radio', 'Rss'
    ]
  },
  business: {
    name: '商务',
    icons: [
      'Calendar', 'Clock', 'Timer', 'Stopwatch', 'DollarSign', 'CreditCard',
      'Banknote', 'Coins', 'ShoppingCart', 'ShoppingBag', 'Store', 'Building',
      'Building2', 'Briefcase', 'Calculator', 'PieChart', 'BarChart', 'TrendingUp'
    ]
  },
  system: {
    name: '系统',
    icons: [
      'Settings', 'Settings2', 'Sliders', 'SlidersHorizontal', 'Cog', 'Wrench',
      'Tool', 'Hammer', 'Screwdriver', 'Database', 'Server', 'HardDrive',
      'Cpu', 'MemoryStick', 'Wifi', 'WifiOff', 'Bluetooth', 'Usb'
    ]
  },
  security: {
    name: '安全',
    icons: [
      'Lock', 'Unlock', 'Key', 'KeyRound', 'Shield', 'ShieldAlert', 'ShieldCheck',
      'ShieldX', 'Eye', 'EyeOff', 'Fingerprint', 'Scan', 'ScanLine', 'UserCheck',
      'UserX', 'Users', 'Crown', 'Award'
    ]
  },
  media: {
    name: '媒体',
    icons: [
      'Image', 'Images', 'Camera', 'CameraOff', 'Video', 'VideoOff', 'Film',
      'Music', 'Music2', 'Music3', 'Music4', 'Headphones', 'Speaker', 'Volume',
      'Volume1', 'Volume2', 'VolumeOff', 'VolumeX', 'Play', 'Pause', 'Square', 'Circle'
    ]
  },
  social: {
    name: '社交',
    icons: [
      'Heart', 'HeartHandshake', 'Star', 'Bookmark', 'Share', 'Share2', 'Link',
      'Link2', 'ExternalLink', 'ThumbsUp', 'ThumbsDown', 'Smile', 'Frown',
      'Meh', 'Laugh', 'Flag', 'Gift', 'PartyPopper', 'Cake'
    ]
  },
  weather: {
    name: '天气',
    icons: [
      'Sun', 'Moon', 'Cloud', 'CloudRain', 'CloudSnow', 'CloudLightning',
      'CloudDrizzle', 'Cloudy', 'Sunrise', 'Sunset', 'Wind', 'Thermometer',
      'Droplets', 'Snowflake', 'Zap', 'Rainbow', 'Umbrella'
    ]
  },
  transport: {
    name: '交通',
    icons: [
      'Car', 'Truck', 'Bus', 'Bike', 'Plane', 'Ship', 'Train', 'Fuel',
      'MapPin', 'Map', 'Route', 'Compass', 'Navigation', 'Anchor', 'Sailboat'
    ]
  }
}

// 所有图标列表
const ALL_ICONS = getAllLucideIcons()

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
  const [activeCategory, setActiveCategory] = useState<string>('common')

  // 过滤图标
  const filteredIcons = useMemo(() => {
    let icons: string[] = []
    
    // 根据分类获取图标
    if (activeCategory === 'all') {
      icons = ALL_ICONS
    } else if (activeCategory in ICON_CATEGORIES) {
      icons = ICON_CATEGORIES[activeCategory as keyof typeof ICON_CATEGORIES].icons
    } else {
      icons = ICON_CATEGORIES.common.icons
    }
    
    // 根据搜索词过滤
    if (searchTerm) {
      const term = searchTerm.toLowerCase()
      icons = icons.filter(icon => 
        icon.toLowerCase().includes(term)
      )
    }
    
    return icons
  }, [searchTerm, activeCategory])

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

  // 切换分类
  const handleCategoryChange = (category: string) => {
    setActiveCategory(category)
    setSearchTerm('') // 切换分类时清空搜索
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
      <PopoverContent className="w-[500px] p-0" align="start">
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

          {/* 分类标签 */}
          <div className="p-3 border-b">
            <div className="flex flex-wrap gap-1">
              <Badge 
                variant={activeCategory === 'common' ? 'default' : 'secondary'}
                className="cursor-pointer text-xs"
                onClick={() => handleCategoryChange('common')}
              >
                常用
              </Badge>
              <Badge 
                variant={activeCategory === 'all' ? 'default' : 'secondary'}
                className="cursor-pointer text-xs"
                onClick={() => handleCategoryChange('all')}
              >
                全部 ({ALL_ICONS.length})
              </Badge>
              {Object.entries(ICON_CATEGORIES).map(([key, category]) => (
                key !== 'common' && (
                  <Badge
                    key={key}
                    variant={activeCategory === key ? 'default' : 'secondary'}
                    className="cursor-pointer text-xs"
                    onClick={() => handleCategoryChange(key)}
                  >
                    {category.name} ({category.icons.length})
                  </Badge>
                )
              ))}
            </div>
          </div>

          {/* 图标网格 */}
          <ScrollArea className="h-[320px]">
            <div className="grid grid-cols-8 gap-1 p-3">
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
                  <span className="text-[9px] truncate w-full text-center leading-tight">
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
          <div className="p-3 border-t text-xs text-muted-foreground flex justify-between">
            <span>共 {filteredIcons.length} 个图标</span>
            {value && (
              <span>当前选择: <Badge variant="outline" className="text-xs">{value}</Badge></span>
            )}
          </div>
        </div>
      </PopoverContent>
    </Popover>
  )
}