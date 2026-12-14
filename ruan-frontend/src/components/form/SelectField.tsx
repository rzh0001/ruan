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
import { X, ChevronDown as ChevronDownIcon } from 'lucide-react'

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
  allowClear = true,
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
            <div className="flex-1 relative group">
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
                  <SelectTrigger className="w-full [&>svg]:hidden group">
                    <SelectValue placeholder={loading ? '加载中...' : placeholder || `请选择${label}`} />
                    {/* 自定义右侧图标区域 */}
                    <div className="flex items-center">
                      {/* 清空按钮 - 平时隐藏，鼠标悬停显示 */}
                      {allowClear && field.value !== null && field.value !== undefined && field.value !== '' && String(field.value).trim() !== '' && (
                        <div
                          className="h-4 w-4 p-0 hover:bg-muted opacity-0 group-hover:opacity-100 transition-opacity duration-200 mr-1 cursor-pointer rounded-(--radius-ui-sm) flex items-center justify-center"
                          onMouseDown={(e) => {
                            e.preventDefault()
                            e.stopPropagation()
                          }}
                          onClick={(e) => {
                            e.preventDefault()
                            e.stopPropagation()
                            field.onChange("")
                          }}
                        >
                          <X className="h-3 w-3 text-muted-foreground/60 hover:text-muted-foreground pointer-events-none" />
                        </div>
                      )}
                      {/* 下拉箭头 - 始终显示 */}
                      <ChevronDownIcon className="h-4 w-4 opacity-50" />
                    </div>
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
                      <SelectItem value="__empty__" disabled className="text-muted-foreground/60">
                        {emptyText}
                      </SelectItem>
                    )}
                  </SelectContent>
                </Select>
              </FormControl>
            </div>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}