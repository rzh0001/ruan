'use client'

import { useState } from 'react'
import { Search, RotateCcw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'

/**
 * 通用搜索表单组件
 * 
 * 简单实用，不过度抽象：
 * - 支持常见的搜索字段类型
 * - 自动处理表单状态
 * - 提供搜索和重置功能
 */

export interface SearchField {
  key: string
  label: string
  type: 'text' | 'select' | 'number'
  placeholder?: string
  options?: { label: string; value: any }[]
  width?: string
}

interface SearchFormProps {
  fields: SearchField[]
  onSearch: (values: Record<string, any>) => void
  onReset: () => void
  loading?: boolean
}

export function SearchForm({ fields, onSearch, onReset, loading }: SearchFormProps) {
  const [values, setValues] = useState<Record<string, any>>({})

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    onSearch(values)
  }

  const handleReset = () => {
    setValues({})
    onReset()
  }

  const hasValues = Object.values(values).some(value => 
    value !== undefined && value !== null && value !== ''
  )

  const renderField = (field: SearchField) => {
    const value = values[field.key]
    
    switch (field.type) {
      case 'select':
        return (
          <Select
            key={field.key}
            value={value !== undefined ? value.toString() : '__all__'}
            onValueChange={(newValue) => 
              setValues(prev => ({ ...prev, [field.key]: newValue === '__all__' ? undefined : newValue }))
            }
          >
            <SelectTrigger className="bg-white" style={{ width: field.width || '120px' }}>
              <SelectValue placeholder={field.placeholder || field.label} />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="__all__">全部{field.label}</SelectItem>
              {field.options?.map(option => (
                <SelectItem key={option.value} value={option.value.toString()}>
                  {option.label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        )
      
      case 'number':
        return (
          <Input
            key={field.key}
            type="number"
            placeholder={field.placeholder || field.label}
            value={value || ''}
            onChange={(e) => 
              setValues(prev => ({ 
                ...prev, 
                [field.key]: e.target.value === '' ? undefined : Number(e.target.value) 
              }))
            }
            className="bg-white"
            style={{ width: field.width || '120px' }}
          />
        )
      
      default:
        return (
          <Input
            key={field.key}
            placeholder={field.placeholder || field.label}
            value={value || ''}
            onChange={(e) => 
              setValues(prev => ({ ...prev, [field.key]: e.target.value || undefined }))
            }
            className="bg-white"
            style={{ width: field.width || '160px' }}
          />
        )
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex items-center gap-4 flex-wrap">
      {fields.map(renderField)}
      
      <Button type="submit" disabled={loading}>
        <Search className={`mr-2 h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
        {loading ? '查询中...' : '搜索'}
      </Button>
      
      {hasValues && (
        <Button type="button" variant="outline" onClick={handleReset} disabled={loading}>
          <RotateCcw className="mr-2 h-4 w-4" />
          重置
        </Button>
      )}
    </form>
  )
}