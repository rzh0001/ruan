'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { DictSelect } from '@/components/DictSelect'

/**
 * 字典选择字段
 */
interface DictSelectFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  dictCode: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  allowClear?: boolean
  valueType?: 'string' | 'number'
  description?: string
}

export function DictSelectField<T extends FieldValues>({
  control,
  name,
  label,
  dictCode,
  required = false,
  disabled = false,
  placeholder,
  allowClear = true,
  valueType = 'string',
  description
}: DictSelectFieldProps<T>) {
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
            <div className="flex-1">
              <FormControl>
                <DictSelect
                  dictCode={dictCode}
                  value={field.value}
                  onValueChange={(value) => {
                    // 处理清空情况
                    if (value === '' || value === undefined) {
                      if (valueType === 'number') {
                        field.onChange(undefined)
                      } else {
                        field.onChange('')
                      }
                      return
                    }
                    
                    // 根据valueType转换值类型
                    if (valueType === 'number') {
                      const numValue = Number(value)
                      field.onChange(isNaN(numValue) ? undefined : numValue)
                    } else {
                      field.onChange(value)
                    }
                  }}
                  onReset={allowClear && !required ? () => {
                    // 根据类型设置正确的空值
                    if (valueType === 'number') {
                      field.onChange(undefined)
                    } else {
                      field.onChange('')
                    }
                  } : undefined}
                  allowClear={allowClear && !required}
                  placeholder={placeholder || `请选择${label}`}
                  disabled={disabled}
                  valueType={valueType}
                  className="w-full"
                />
              </FormControl>
              {description && (
                <p className="text-xs text-muted-foreground mt-1">{description}</p>
              )}
            </div>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}