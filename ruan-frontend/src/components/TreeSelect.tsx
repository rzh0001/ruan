'use client'

import { useState } from 'react'
import { Check, ChevronDown, ChevronRight, X } from 'lucide-react'
import { cn } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'

export interface TreeSelectItem {
  value: number
  label: string
  children?: TreeSelectItem[]
  disabled?: boolean
}

interface TreeSelectProps {
  data: TreeSelectItem[]
  value?: number | null // 允许null值
  onValueChange?: (value: number | undefined) => void // 允许传递undefined来清空
  placeholder?: string
  loading?: boolean
  disabled?: boolean
  className?: string
  allowClear?: boolean // 是否允许清空
}

export function TreeSelect({
  data,
  value,
  onValueChange,
  placeholder = '请选择',
  loading = false,
  disabled = false,
  className,
  allowClear = false,
}: TreeSelectProps) {
  const [open, setOpen] = useState(false)
  const [expandedKeys, setExpandedKeys] = useState<Set<number>>(new Set())

  // 查找选中项的标签
  const findLabel = (items: TreeSelectItem[], targetValue: number): string | null => {
    for (const item of items) {
      if (item.value === targetValue) {
        return item.label
      }
      if (item.children) {
        const childLabel = findLabel(item.children, targetValue)
        if (childLabel) return childLabel
      }
    }
    return null
  }

  const selectedLabel = (value !== undefined && value !== null) ? findLabel(data, value) : null

  // 切换展开状态
  const toggleExpanded = (key: number, e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    const newExpanded = new Set(expandedKeys)
    if (newExpanded.has(key)) {
      newExpanded.delete(key)
    } else {
      newExpanded.add(key)
    }
    setExpandedKeys(newExpanded)
  }

  // 渲染树节点
  const renderTreeNode = (items: TreeSelectItem[], level = 0): React.ReactNode[] => {
    const nodes: React.ReactNode[] = []
    
    items.forEach((item) => {
      const hasChildren = item.children && item.children.length > 0
      const isExpanded = expandedKeys.has(item.value)
      const isSelected = value === item.value

      // 主节点
      nodes.push(
        <DropdownMenuItem
          key={item.value}
          onSelect={(e) => {
            e.preventDefault()
            if (!item.disabled) {
              onValueChange?.(item.value)
              setOpen(false)
            }
          }}
          disabled={item.disabled}
          className={cn(
            'flex items-center gap-2 cursor-pointer',
            item.disabled && 'opacity-50 cursor-not-allowed'
          )}
          style={{ paddingLeft: `${8 + level * 16}px` }}
        >
          {hasChildren ? (
            <Button
              variant="ghost"
              size="sm"
              className="h-4 w-4 p-0 hover:bg-gray-100 rounded-sm"
              onClick={(e) => toggleExpanded(item.value, e)}
              type="button"
            >
              {isExpanded ? (
                <ChevronDown className="h-3 w-3" />
              ) : (
                <ChevronRight className="h-3 w-3" />
              )}
            </Button>
          ) : (
            <div className="w-4" />
          )}
          
          <Check
            className={cn(
              'h-4 w-4',
              isSelected ? 'opacity-100' : 'opacity-0'
            )}
          />
          
          <span className="flex-1 truncate">{item.label}</span>
        </DropdownMenuItem>
      )

      // 子节点（如果展开）
      if (hasChildren && isExpanded) {
        nodes.push(...renderTreeNode(item.children!, level + 1))
      }
    })

    return nodes
  }

  // 清空选择
  const handleClear = (e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    onValueChange?.(undefined)
  }

  return (
    <DropdownMenu open={open} onOpenChange={setOpen}>
      <DropdownMenuTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className={cn('w-full justify-between h-10 group', className)}
          disabled={loading || disabled}
        >
          <span className="flex-1 text-left truncate">
            {loading ? (
              '加载中...'
            ) : selectedLabel ? (
              selectedLabel
            ) : (
              <span className="text-muted-foreground">{placeholder}</span>
            )}
          </span>
          {/* 自定义右侧图标区域 */}
          <div className="flex items-center ml-2">
            {/* 清空按钮 - 平时隐藏，鼠标悬停显示 */}
            {allowClear && selectedLabel && (
              <button
                type="button"
                className="h-4 w-4 p-0 hover:bg-gray-100 opacity-0 group-hover:opacity-100 transition-opacity duration-200 rounded-sm flex items-center justify-center mr-1"
                onClick={handleClear}
              >
                <X className="h-3 w-3 text-gray-400 hover:text-gray-600" />
              </button>
            )}
            {/* 下拉箭头 - 始终显示 */}
            <ChevronDown className="h-4 w-4 shrink-0 opacity-50" />
          </div>
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent className="min-w-[200px] w-[var(--radix-dropdown-menu-trigger-width)] p-0" align="start">
        <div className="max-h-60 overflow-y-auto">
          {data.length > 0 ? (
            renderTreeNode(data)
          ) : (
            <DropdownMenuItem disabled>
              暂无数据
            </DropdownMenuItem>
          )}
        </div>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}