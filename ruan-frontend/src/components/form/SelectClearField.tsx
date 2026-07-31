'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import {
  SelectClear,
  SelectClearContent,
  SelectClearItem,
  SelectClearTrigger,
  SelectClearValue,
} from '@/components/ui/select-clear'

/**
 * 通用选择字段选项
 */
export interface SelectClearOption {
  label: string
  value: string | number
  disabled?: boolean
}

interface SelectClearFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  options: SelectClearOption[]
  required?: boolean
  disabled?: boolean
  placeholder?: string
  loading?: boolean
  emptyText?: string
}

/**
 * 基于新的SelectClear组件的表单字段
 */
export function SelectClearField<T extends FieldValues>({
  control,
  name,
  label,
  options,
  required = false,
  disabled = false,
  placeholder,
  loading = false,
  emptyText = '暂无数据'
}: SelectClearFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => {
        const hasValue = field.value !== null && field.value !== undefined && field.value !== ""
        
        return (
          <FormItem>
            <div className="flex items-center gap-4">
              <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
                {label}
              </FormLabel>
              <div className="flex-1 flex items-center gap-2">
                <span className="text-red-500 w-3 text-center shrink-0">
                  {required ? '*' : ''}
                </span>
                <div className="flex-1">
                  <FormControl>
                    <SelectClear
                      value={hasValue ? String(field.value) : ""}
                      onValueChange={(value) => {
                        if (value === "" || value === undefined) {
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
                      <SelectClearTrigger
                        className="w-full"
                        hasValue={hasValue}
                        onClear={() => field.onChange("")}
                      >
                        <SelectClearValue placeholder={loading ? '加载中...' : placeholder || `请选择${label}`} />
                      </SelectClearTrigger>
                      <SelectClearContent>
                        {/* 选项列表 */}
                        {options.map((option) => (
                          <SelectClearItem 
                            key={String(option.value)} 
                            value={String(option.value)}
                            disabled={option.disabled}
                          >
                            {option.label}
                          </SelectClearItem>
                        ))}
                        
                        {/* 空数据提示 */}
                        {options.length === 0 && !loading && (
                          <SelectClearItem value="__empty__" disabled className="text-muted-foreground/60">
                            {emptyText}
                          </SelectClearItem>
                        )}
                      </SelectClearContent>
                    </SelectClear>
                  </FormControl>
                </div>
              </div>
            </div>
            <div className="ml-28">
              <FormMessage />
            </div>
          </FormItem>
        )
      }}
    />
  )
}

export default SelectClearField