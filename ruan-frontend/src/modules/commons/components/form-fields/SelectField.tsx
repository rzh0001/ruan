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
        <FormItem className="space-y-2">
          <FormLabel className="flex items-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <FormControl>
            <Select
              value={field.value ? String(field.value) : undefined}
              onValueChange={(value) => {
                if (value === '__clear__') {
                  field.onChange('')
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
                {/* 清空选项 */}
                {allowClear && field.value && (
                  <SelectItem value="__clear__" className="text-gray-500">
                    清空选择
                  </SelectItem>
                )}
                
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
          <FormMessage />
        </FormItem>
      )}
    />
  )
}