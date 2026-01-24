'use client'

import React, { useMemo } from 'react'
import { X, ChevronDown } from 'lucide-react'
import { cn } from '@/lib/utils'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { useDictData } from '@/hooks/useDictData'

/**
 * 字典选择组件
 * 根据字典标识自动加载字典数据并渲染为下拉选择框
 */

interface DictSelectProps {
  /** 字典标识 */
  dictCode: string
  /** 当前值 */
  value?: string | number
  /** 值变化回调 */
  onValueChange?: (value: string) => void
  /** 占位符 */
  placeholder?: string
  /** 是否禁用 */
  disabled?: boolean
  /** 是否允许清空 */
  allowClear?: boolean
  /** 自定义样式类名 */
  className?: string
  /** 值类型：string 或 number */
  valueType?: 'string' | 'number'
}

export function DictSelect({
  dictCode,
  value,
  onValueChange,
  placeholder = '请选择',
  disabled = false,
  allowClear = false,
  className,
  valueType = 'string'
}: DictSelectProps) {
  // 获取字典数据
  const { data: dictItems, isLoading: loading, error } = useDictData(dictCode)

  // 格式化显示值 - 确保值的类型正确
  const formatValue = (val: string | number | undefined) => {
    if (val === undefined || val === null || val === '') {
      return undefined
    }
    // 确保返回字符串，支持数字类型的初始值
    return String(val)
  }

  // 处理值变化
  const handleValueChange = (selectedValue: string) => {
    if (selectedValue === '__clear__') {
      onValueChange?.('')
      return
    }
    
    // 直接传递字符串值，让上层组件处理类型转换
    onValueChange?.(selectedValue)
  }

  // 如果加载中，显示加载状态
  if (loading) {
    return (
      <Select disabled value={formatValue(value)}>
        <SelectTrigger className={className}>
          <SelectValue placeholder="加载中..." />
        </SelectTrigger>
      </Select>
    )
  }

  // 如果加载失败，显示错误状态
  if (error) {
    return (
      <Select disabled value={formatValue(value)}>
        <SelectTrigger className={className}>
          <SelectValue placeholder="加载失败" />
        </SelectTrigger>
      </Select>
    )
  }

  return (
    <Select
      value={formatValue(value)}
      onValueChange={handleValueChange}
      disabled={disabled}
    >
      <SelectTrigger className={cn("w-full [&>svg]:hidden group", className)}>
        <SelectValue placeholder={placeholder} />
        {/* 自定义右侧图标区域 */}
        <div className="flex items-center">
          {/* 清空按钮 - 平时隐藏，鼠标悬停显示 */}
          {allowClear && value !== undefined && value !== null && value !== '' && (
            <button
              type="button"
              className="h-4 w-4 p-0 hover:bg-gray-100 opacity-0 group-hover:opacity-100 transition-opacity duration-200 rounded-sm flex items-center justify-center mr-1"
              onClick={(e) => {
                e.preventDefault()
                e.stopPropagation()
                onValueChange?.('')
              }}
            >
              <X className="h-3 w-3 text-gray-400 hover:text-gray-600" />
            </button>
          )}
          {/* 下拉箭头 - 始终显示 */}
          <ChevronDown className="h-4 w-4 opacity-50" />
        </div>
      </SelectTrigger>
      <SelectContent>
        {/* 字典选项 */}
        {dictItems?.map((item) => (
          <SelectItem key={item.id} value={item.dictValue}>
            {item.dictLabel}
          </SelectItem>
        ))}
        
        {/* 空数据提示 */}
        {(!dictItems || dictItems.length === 0) && (
          <SelectItem value="__empty__" disabled className="text-gray-400">
            暂无数据
          </SelectItem>
        )}
      </SelectContent>
    </Select>
  )
}

/**
 * 字典多选组件
 */
interface DictMultiSelectProps extends Omit<DictSelectProps, 'value' | 'onValueChange'> {
  /** 当前值数组 */
  value?: (string | number)[]
  /** 值变化回调 */
  onValueChange?: (values: (string | number)[]) => void
}

export function DictMultiSelect({
  dictCode,
  value = [],
  onValueChange,
  placeholder = '请选择',
  disabled = false,
  className,
  valueType = 'string'
}: DictMultiSelectProps) {
  // 获取字典数据
  const { data: dictItems, isLoading: loading, error } = useDictData(dictCode)

  // 处理值变化
  const handleValueChange = (selectedValue: string) => {
    const currentValues = value || []
    const convertedValue = valueType === 'number' ? Number(selectedValue) : selectedValue
    
    if (currentValues.includes(convertedValue)) {
      // 如果已选中，则取消选择
      onValueChange?.(currentValues.filter(v => v !== convertedValue))
    } else {
      // 如果未选中，则添加选择
      onValueChange?.([...currentValues, convertedValue])
    }
  }

  // 获取显示文本
  const getDisplayText = () => {
    if (!value || value.length === 0) {
      return placeholder
    }
    
    if (!dictItems) {
      return `已选择 ${value.length} 项`
    }
    
    const selectedLabels = value
      .map(val => {
        const item = dictItems.find(item => 
          valueType === 'number' 
            ? Number(item.dictValue) === val 
            : item.dictValue === val
        )
        return item?.dictLabel
      })
      .filter(Boolean)
    
    if (selectedLabels.length <= 2) {
      return selectedLabels.join(', ')
    }
    
    return `${selectedLabels.slice(0, 2).join(', ')} 等 ${selectedLabels.length} 项`
  }

  if (loading) {
    return (
      <Select disabled>
        <SelectTrigger className={className}>
          <SelectValue placeholder="加载中..." />
        </SelectTrigger>
      </Select>
    )
  }

  if (error) {
    return (
      <Select disabled>
        <SelectTrigger className={className}>
          <SelectValue placeholder="加载失败" />
        </SelectTrigger>
      </Select>
    )
  }

  return (
    <Select disabled={disabled}>
      <SelectTrigger className={className}>
        <SelectValue placeholder={getDisplayText()} />
      </SelectTrigger>
      <SelectContent>
        {dictItems?.map((item) => {
          const itemValue = valueType === 'number' ? Number(item.dictValue) : item.dictValue
          const isSelected = value.includes(itemValue)
          
          return (
            <SelectItem 
              key={item.id} 
              value={item.dictValue}
              onSelect={() => handleValueChange(item.dictValue)}
              className={isSelected ? 'bg-blue-50' : ''}
            >
              <div className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={isSelected}
                  onChange={() => {}}
                  className="rounded"
                />
                {item.dictLabel}
              </div>
            </SelectItem>
          )
        })}
        
        {(!dictItems || dictItems.length === 0) && (
          <SelectItem value="__empty__" disabled className="text-gray-400">
            暂无数据
          </SelectItem>
        )}
      </SelectContent>
    </Select>
  )
}