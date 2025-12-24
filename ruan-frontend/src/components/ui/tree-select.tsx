"use client"

import * as React from "react"
import { Check, ChevronDown, ChevronRight, X } from "lucide-react"

import { cn } from "@/lib/utils"
import { Button } from "@/components/ui/button"
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover"
import { ScrollArea } from "@/components/ui/scroll-area"

export interface TreeSelectItem {
  value: string | number
  label: string
  children?: TreeSelectItem[]
  disabled?: boolean
}

interface TreeSelectProps {
  data: TreeSelectItem[]
  value?: string | number | null
  onValueChange?: (value: string | number | undefined) => void
  placeholder?: string
  className?: string
  disabled?: boolean
  allowClear?: boolean
}

export function TreeSelect({
  data,
  value,
  onValueChange,
  placeholder = "请选择...",
  className,
  disabled = false,
  allowClear = false,
}: TreeSelectProps) {
  const [open, setOpen] = React.useState(false)
  const [expandedKeys, setExpandedKeys] = React.useState<Set<string | number>>(new Set())

  // 查找选中项的标签
  const findLabel = (items: TreeSelectItem[], targetValue: string | number): string | null => {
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
  const toggleExpanded = (key: string | number, e: React.MouseEvent) => {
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

  // 处理选择
  const handleSelect = (selectedValue: string | number) => {
    onValueChange?.(selectedValue)
    setOpen(false)
  }

  // 清空选择
  const handleClear = (e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    onValueChange?.(undefined)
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
        <div
          key={item.value}
          className={cn(
            "flex items-center gap-2 px-2 py-1.5 text-sm cursor-pointer hover:bg-accent hover:text-accent-foreground rounded-sm",
            item.disabled && "opacity-50 cursor-not-allowed hover:bg-transparent",
            isSelected && "bg-accent text-accent-foreground"
          )}
          style={{ paddingLeft: `${8 + level * 16}px` }}
          onClick={() => {
            if (!item.disabled) {
              handleSelect(item.value)
            }
          }}
        >
          {hasChildren ? (
            <Button
              variant="ghost"
              size="sm"
              className="h-4 w-4 p-0 hover:bg-accent-foreground/10"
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
              "h-4 w-4 shrink-0",
              isSelected ? "opacity-100" : "opacity-0"
            )}
          />
          
          <span className="flex-1 truncate">{item.label}</span>
        </div>
      )

      // 子节点（如果展开）
      if (hasChildren && isExpanded) {
        nodes.push(...renderTreeNode(item.children!, level + 1))
      }
    })

    return nodes
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className={cn("w-full justify-between h-10", className)}
          disabled={disabled}
        >
          <span className="flex-1 text-left truncate">
            {selectedLabel ? (
              selectedLabel
            ) : (
              <span className="text-muted-foreground">{placeholder}</span>
            )}
          </span>
          <div className="flex items-center gap-1 ml-2">
            {allowClear && selectedLabel && (
              <Button
                variant="ghost"
                size="sm"
                className="h-4 w-4 p-0 hover:bg-muted rounded-full"
                onClick={handleClear}
                type="button"
              >
                <X className="h-3 w-3" />
              </Button>
            )}
            <ChevronDown className="h-4 w-4 shrink-0 opacity-50" />
          </div>
        </Button>
      </PopoverTrigger>
      <PopoverContent 
        className="w-[var(--radix-popover-trigger-width)] p-0" 
        align="start"
        side="bottom"
      >
        <ScrollArea className="max-h-60">
          <div className="p-1">
            {data.length > 0 ? (
              renderTreeNode(data)
            ) : (
              <div className="py-6 text-center text-sm text-muted-foreground">
                暂无数据
              </div>
            )}
          </div>
        </ScrollArea>
      </PopoverContent>
    </Popover>
  )
}