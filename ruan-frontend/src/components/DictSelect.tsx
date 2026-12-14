'use client'

import React from 'react'
import { cn } from '@/lib/utils'
import {
  SelectClear,
  SelectClearContent,
  SelectClearItem,
  SelectClearTrigger,
  SelectClearValue,
} from '@/components/ui/select-clear'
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

// 使用React.memo优化性能，避免不必要的重渲染
export const DictSelect = React.memo(function DictSelect({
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
  const formatValue = React.useCallback((val: string | number | undefined) => {
    if (val === undefined || val === null || val === '') {
      return ''
    }
    // 确保返回字符串，支持数字类型的初始值
    return String(val)
  }, [])

  // 当前是否有值
  const hasValue = React.useMemo(() => {
    const formattedValue = formatValue(value)
    return formattedValue !== '' && formattedValue !== 'undefined'
  }, [value, formatValue])

  // 处理值变化
  const handleValueChange = React.useCallback((selectedValue: string) => {
    // 如果选择的是空值，传递空字符串
    if (selectedValue === '' || selectedValue === '__empty__') {
      onValueChange?.('')
      return
    }
    // 根据 valueType 转换后传递
    const convertedValue = valueType === 'number' ? Number(selectedValue) : selectedValue
    onValueChange?.(String(convertedValue))
  }, [onValueChange, valueType])

  // 处理重置
  const handleReset = React.useCallback(() => {
    // 调用重置回调，传递空字符串
    onValueChange?.('')
    if (onReset) {
      onReset()
    }
  }, [onValueChange, onReset])

  // 如果加载中，显示加载状态
  if (loading) {
    return (
      <SelectClear disabled value="">
        <SelectClearTrigger className={className} hasValue={false}>
          <SelectClearValue placeholder="加载中..." />
        </SelectClearTrigger>
      </SelectClear>
    )
  }

  // 如果加载失败，显示错误状态
  if (error) {
    return (
      <SelectClear disabled value="">
        <SelectClearTrigger className={className} hasValue={false}>
          <SelectClearValue placeholder="加载失败" />
        </SelectClearTrigger>
      </SelectClear>
    )
  }

  return (
    <SelectClear
      value={formatValue(value)}
      onValueChange={handleValueChange}
      disabled={disabled}
      key={`${dictCode}-${formatValue(value)}`} // 更好的 key
    >
      <SelectClearTrigger 
        className={cn("w-full", className)}
        hasValue={hasValue}
        onClear={allowClear && hasValue ? handleReset : undefined}
      >
        <SelectClearValue placeholder={placeholder} />
      </SelectClearTrigger>
      <SelectClearContent>
        {/* 字典选项 */}
        {dictItems?.map((item) => (
          <SelectClearItem key={item.dictValue} value={item.dictValue}>
            {item.dictLabel}
          </SelectClearItem>
        ))}
        
        {/* 空数据提示 */}
        {(!dictItems || dictItems.length === 0) && (
          <SelectClearItem value="__empty__" disabled className="text-muted-foreground/60">
            暂无数据
          </SelectClearItem>
        )}
      </SelectClearContent>
    </SelectClear>
  )
})

/**
 * 字典多选组件
 */
interface DictMultiSelectProps extends Omit<DictSelectProps, 'value' | 'onValueChange'> {
  /** 当前值数组 */
  value?: (string | number)[]
  /** 值变化回调 */
  onValueChange?: (values: (string | number)[]) => void
}

export const DictMultiSelect = React.memo(function DictMultiSelect({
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
  const handleValueChange = React.useCallback((selectedValue: string) => {
    const currentValues = value || []
    const convertedValue = valueType === 'number' ? Number(selectedValue) : selectedValue
    
    if (currentValues.includes(convertedValue)) {
      // 如果已选中，则取消选择
      onValueChange?.(currentValues.filter(v => v !== convertedValue))
    } else {
      // 如果未选中，则添加选择
      onValueChange?.([...currentValues, convertedValue])
    }
  }, [value, valueType, onValueChange])

  // 获取显示文本
  const getDisplayText = React.useCallback(() => {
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
  }, [value, dictItems, valueType, placeholder])

  if (loading) {
    return (
      <SelectClear disabled>
        <SelectClearTrigger className={className} hasValue={false}>
          <SelectClearValue placeholder="加载中..." />
        </SelectClearTrigger>
      </SelectClear>
    )
  }

  if (error) {
    return (
      <SelectClear disabled>
        <SelectClearTrigger className={className} hasValue={false}>
          <SelectClearValue placeholder="加载失败" />
        </SelectClearTrigger>
      </SelectClear>
    )
  }

  return (
    <SelectClear disabled={disabled}>
      <SelectClearTrigger className={className} hasValue={false}>
        <SelectClearValue placeholder={getDisplayText()} />
      </SelectClearTrigger>
      <SelectClearContent>
        {dictItems?.map((item) => {
          const itemValue = valueType === 'number' ? Number(item.dictValue) : item.dictValue
          const isSelected = value.includes(itemValue)
          
          return (
            <SelectClearItem 
              key={item.dictValue} 
              value={item.dictValue}
              onSelect={() => handleValueChange(item.dictValue)}
              className={isSelected ? 'bg-primary/5' : ''}
            >
              <div className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={isSelected}
                  onChange={() => {}}
                  className="rounded-(--radius-ui-sm)"
                />
                {item.dictLabel}
              </div>
            </SelectClearItem>
          )
        })}
        
        {(!dictItems || dictItems.length === 0) && (
          <SelectClearItem value="__empty__" disabled className="text-muted-foreground/60">
            暂无数据
          </SelectClearItem>
        )}
      </SelectClearContent>
    </SelectClear>
  )
})