'use client'

import React, { useState } from 'react'
import { Search, RotateCcw, ChevronsDown, ChevronsUp } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  SelectClear,
  SelectClearContent,
  SelectClearItem,
  SelectClearTrigger,
  SelectClearValue,
} from '@/components/ui/select-clear'

/**
 * 通用搜索表单组件
 * 
 * 简单实用，不过度抽象：
 * - 支持常见的搜索字段类型
 * - 自动处理表单状态
 * - 提供搜索和重置功能
 * - 支持查询条件过多时的折叠/展开功能
 */

export type SearchValue = string | number | undefined

/** 稳定的空初始值对象，避免默认参数每次渲染都生成新引用 */
const EMPTY_INITIAL_VALUES: Record<string, SearchValue> = {}

export interface SearchField {
  key: string
  label: string
  type: 'text' | 'select' | 'number'
  placeholder?: string
  options?: { label: string; value: string | number }[]
  width?: string
}

interface SearchFormProps {
  fields: SearchField[]
  initialValues?: Record<string, SearchValue> // 新增：初始值
  onSearch: (values: Record<string, SearchValue>) => void
  onReset: () => void
  loading?: boolean
  /** 默认显示的字段数量，超过此数量时会折叠 */
  defaultVisibleCount?: number
  /** 是否禁用折叠功能 */
  disableCollapse?: boolean
  /** 额外的按钮组件，会显示在按钮区域的右侧 */
  extraButtons?: React.ReactNode
}

export function SearchForm({ 
  fields, 
  initialValues = EMPTY_INITIAL_VALUES, 
  onSearch, 
  onReset, 
  loading,
  defaultVisibleCount = 4,
  disableCollapse = false,
  extraButtons
}: SearchFormProps) {
  const [values, setValues] = useState<Record<string, SearchValue>>(initialValues)
  const [prevInitialValues, setPrevInitialValues] = useState(initialValues)
  const [isExpanded, setIsExpanded] = useState(false)

  // 初始值变化时同步表单值：采用 React 官方"渲染期根据 prop 调整 state"的模式，
  // 配合 prev 引用比较，避免在 effect 中 setState 造成级联渲染。
  if (prevInitialValues !== initialValues) {
    setPrevInitialValues(initialValues)
    setValues(initialValues)
  }

  // 判断是否需要显示折叠功能
  const shouldShowCollapse = !disableCollapse && fields.length > defaultVisibleCount

  // 获取当前显示的字段
  const visibleFields = shouldShowCollapse && !isExpanded 
    ? fields.slice(0, defaultVisibleCount)
    : fields

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    onSearch(values)
  }

  const handleReset = () => {
    // 直接清空所有搜索字段，只保留分页参数
    const resetValues: Record<string, SearchValue> = {}
    
    // 保留分页参数
    if (initialValues.pageNum !== undefined) resetValues.pageNum = 1
    if (initialValues.pageSize !== undefined) resetValues.pageSize = initialValues.pageSize
    
    setValues(resetValues)
    onReset()
  }

  const hasValues = Object.values(values).some(value => 
    value !== undefined && value !== null && value !== ''
  )

  const renderField = (field: SearchField) => {
    const value = values[field.key]
    // 统一的默认宽度，让所有字段看起来更整齐
    const defaultWidth = field.width || '160px'
    
    switch (field.type) {
      case 'select':
        return (
          <SelectClear
            key={field.key}
            value={value !== undefined && value !== null && value !== '' ? value.toString() : ''}
            onValueChange={(newValue) => 
              setValues(prev => ({ ...prev, [field.key]: newValue || undefined }))
            }
          >
              <SelectClearTrigger 
              className="bg-card" 
              style={{ width: defaultWidth }}
              hasValue={Boolean(value !== undefined && value !== null && value !== '')}
              onClear={() => setValues(prev => ({ ...prev, [field.key]: undefined }))}
            >
              <SelectClearValue placeholder={field.placeholder || `请选择${field.label}`} />
            </SelectClearTrigger>
            <SelectClearContent>
              {field.options?.map(option => (
                <SelectClearItem key={option.value} value={option.value.toString()}>
                  {option.label}
                </SelectClearItem>
              ))}
            </SelectClearContent>
          </SelectClear>
        )
      
      case 'number':
        return (
          <Input
            key={field.key}
            type="number"
            allowClear
            placeholder={field.placeholder || field.label}
            value={value !== undefined && value !== null ? value.toString() : ''}
            onChange={(e) => 
              setValues(prev => ({ 
                ...prev, 
                [field.key]: e.target.value === '' ? undefined : Number(e.target.value) 
              }))
            }
            className="bg-card"
            style={{ width: defaultWidth }}
          />
        )
      
      default:
        return (
          <Input
            key={field.key}
            allowClear
            placeholder={field.placeholder || field.label}
            value={value !== undefined && value !== null ? value.toString() : ''}
            onChange={(e) => 
              setValues(prev => ({ ...prev, [field.key]: e.target.value || undefined }))
            }
            className="bg-card"
            style={{ width: defaultWidth }}
          />
        )
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-3">
      {/* 上方：输入字段区域 */}
      <div className="flex items-center gap-3 flex-wrap">
        {/* 显示的字段（默认字段 + 展开时的额外字段） */}
        {(shouldShowCollapse && !isExpanded ? visibleFields : fields).map(renderField)}
      </div>
      
      {/* 下方：操作按钮区域 */}
      <div className="flex items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <Button type="submit" disabled={loading}>
            <Search className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
            {loading ? '查询中...' : '搜索'}
          </Button>
          
          {hasValues && (
            <Button type="button" variant="outline" onClick={handleReset} disabled={loading}>
              <RotateCcw className="h-4 w-4" />
              重置
            </Button>
          )}
          
          {/* 展开/收起按钮 */}
          {shouldShowCollapse && (
            <Button
              type="button"
              variant="outline"
              onClick={() => setIsExpanded(!isExpanded)}
              className="px-2"
              title={isExpanded ? '收起更多条件' : `展开更多条件 (${fields.length - defaultVisibleCount} 个)`}
            >
              {isExpanded ? (
                <ChevronsUp className="h-4 w-4" />
              ) : (
                <ChevronsDown className="h-4 w-4" />
              )}
            </Button>
          )}
        </div>
        
        {/* 额外按钮 - 在右上方 */}
        {extraButtons && (
          <div className="flex items-center gap-2">
            {extraButtons}
          </div>
        )}
      </div>
    </form>
  )
}