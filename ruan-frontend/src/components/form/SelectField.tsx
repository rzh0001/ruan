'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Button } from '@/components/ui/button'
import { X } from 'lucide-react'

/**
 * 通用选择字段
 */
export interface SelectOption {
  label: string
  value: string | number
  disabled?: boolean
}

interface SelectFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  options: SelectOption[]
  required?: boolean
  disabled?: boolean
  placeholder?: string
  allowClear?: boolean
  loading?: boolean
  emptyText?: string
}

export function SelectField<T extends FieldValues>({
  control,
  name,
  label,
  options,
  required = false,
  disabled = false,
  placeholder,
  allowClear = false,
  loading = false,
  emptyText = '暂无数据'
}: SelectFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="flex items-center gap-4">
          <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
            {label}
          </FormLabel>
          <div className="flex-1 flex items-center gap-2">
            <span className="text-red-500 w-3 text-center shrink-0">
              {required ? '*' : ''}
            </span>
            <div className="flex-1 relative">
              <FormControl>
                <Select
                  value={field.value !== null && field.value !== undefined && field.value !== "" ? String(field.value) : ""}
                  onValueChange={(value) => {
                    if (value === "") {
                      field.onChange("")
                      return
                    }
                    // 根据原始选项的值类型进行转换
                    const option = options.find(opt => String(opt.value) === value)
                    if (option) {
                      field.onChange(option.value)
                    } else {
                      field.onChange(value)
                    }
                  }}
                  disabled={disabled || loading}
                >
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder={loading ? '加载中...' : placeholder || `请选择${label}`} />
                  </SelectTrigger>
                  <SelectContent>
                    {/* 选项列表 */}
                    {options.map((option) => (
                      <SelectItem 
                        key={String(option.value)} 
                        value={String(option.value)}
                        disabled={option.disabled}
                      >
                        {option.label}
                      </SelectItem>
                    ))}
                    
                    {/* 空数据提示 */}
                    {options.length === 0 && !loading && (
                      <SelectItem value="__empty__" disabled className="text-gray-400">
                        {emptyText}
                      </SelectItem>
                    )}
                  </SelectContent>
                </Select>
              </FormControl>
              
              {/* 清空按钮 */}
              {allowClear && field.value !== null && field.value !== undefined && field.value !== '' && String(field.value).trim() !== '' && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="absolute right-7 top-1/2 -translate-y-1/2 h-6 w-6 p-0 hover:bg-gray-100 z-10 bg-white/80"
                  onClick={(e) => {
                    e.preventDefault()
                    e.stopPropagation()
                    console.log('清空按钮被点击', field.name, '当前值:', field.value) // 调试日志
                    field.onChange("")
                  }}
                  disabled={disabled || loading}
                >
                  <X className="h-3 w-3 text-gray-400 hover:text-gray-600" />
                </Button>
              )}
            </div>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}