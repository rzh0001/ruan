'use client'

import React from 'react'
import { cn } from '@/lib/utils'
import {
  SelectWithClear,
  SelectWithClearContent,
  SelectWithClearItem,
  SelectWithClearTrigger,
  SelectWithClearValue,
} from '@/components/ui/select-with-clear'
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
  /** 重置回调 */
  onReset?: () => void
  /** 占位符 */
  placeholder?: string
  /** 是否禁用 */
  disabled?: boolean
  /** 自定义样式类名 */
  className?: string
  /** 值类型：string 或 number */
  valueType?: 'string' | 'number'
  /** 是否允许清空 */
  allowClear?: boolean
}

export function DictSelect({
  dictCode,
  value,
  onValueChange,
  onReset,
  placeholder = '请选择',
  disabled = false,
  className,
  valueType = 'string',
  allowClear = true
}: DictSelectProps) {
  // 获取字典数据
  const { data: dictItems, isLoading: loading, error } = useDictData(dictCode)

  // 格式化显示值 - 确保值的类型正确
  const formatValue = (val: string | number | undefined) => {
    if (val === undefined || val === null || val === '') {
      return ''
    }
    // 确保返回字符串，支持数字类型的初始值
    return String(val)
  }

  // 当前是否有值
  const hasValue = React.useMemo(() => {
    const formattedValue = formatValue(value)
    return formattedValue !== '' && formattedValue !== 'undefined'
  }, [value])

  // 处理值变化
  const handleValueChange = (selectedValue: string) => {
    // 直接传递字符串值，让上层组件处理类型转换
    onValueChange?.(selectedValue)
  }

  // 处理重置
  const handleReset = () => {
    if (onReset) {
      onReset()
    }
  }

  // 如果加载中，显示加载状态
  if (loading) {
    return (
      <SelectWithClear disabled value="">
        <SelectWithClearTrigger className={className} allowClear={false}>
          <SelectWithClearValue placeholder="加载中..." />
        </SelectWithClearTrigger>
      </SelectWithClear>
    )
  }

  // 如果加载失败，显示错误状态
  if (error) {
    return (
      <SelectWithClear disabled value="">
        <SelectWithClearTrigger className={className} allowClear={false}>
          <SelectWithClearValue placeholder="加载失败" />
        </SelectWithClearTrigger>
      </SelectWithClear>
    )
  }

  return (
    <SelectWithClear
      value={formatValue(value)}
      onValueChange={handleValueChange}
      disabled={disabled}
      key={`${dictCode}-${formatValue(value)}`} // 更好的 key
    >
      <SelectWithClearTrigger 
        className={cn("w-full", className)}
        value={formatValue(value)}
        onReset={allowClear && hasValue ? handleReset : undefined}
        allowClear={allowClear}
      >
        <SelectWithClearValue placeholder={placeholder} />
      </SelectWithClearTrigger>
      <SelectWithClearContent>
        {/* 字典选项 */}
        {dictItems?.map((item) => (
          <SelectWithClearItem key={item.id} value={item.dictValue}>
            {item.dictLabel}
          </SelectWithClearItem>
        ))}
        
        {/* 空数据提示 */}
        {(!dictItems || dictItems.length === 0) && (
          <SelectWithClearItem value="__empty__" disabled className="text-gray-400">
            暂无数据
          </SelectWithClearItem>
        )}
      </SelectWithClearContent>
    </SelectWithClear>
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
      <SelectWithClear disabled>
        <SelectWithClearTrigger className={className} allowClear={false}>
          <SelectWithClearValue placeholder="加载中..." />
        </SelectWithClearTrigger>
      </SelectWithClear>
    )
  }

  if (error) {
    return (
      <SelectWithClear disabled>
        <SelectWithClearTrigger className={className} allowClear={false}>
          <SelectWithClearValue placeholder="加载失败" />
        </SelectWithClearTrigger>
      </SelectWithClear>
    )
  }

  return (
    <SelectWithClear disabled={disabled}>
      <SelectWithClearTrigger className={className} allowClear={false}>
        <SelectWithClearValue placeholder={getDisplayText()} />
      </SelectWithClearTrigger>
      <SelectWithClearContent>
        {dictItems?.map((item) => {
          const itemValue = valueType === 'number' ? Number(item.dictValue) : item.dictValue
          const isSelected = value.includes(itemValue)
          
          return (
            <SelectWithClearItem 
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
            </SelectWithClearItem>
          )
        })}
        
        {(!dictItems || dictItems.length === 0) && (
          <SelectWithClearItem value="__empty__" disabled className="text-gray-400">
            暂无数据
          </SelectWithClearItem>
        )}
      </SelectWithClearContent>
    </SelectWithClear>
  )
}