'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { DictSelect } from '@/modules/commons/components/DictSelect'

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
  allowClear = false,
  valueType = 'string',
  description
}: DictSelectFieldProps<T>) {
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
            <DictSelect
              dictCode={dictCode}
              value={field.value}
              onValueChange={(value) => {
                // 根据valueType转换值类型
                if (valueType === 'number' && value !== '') {
                  field.onChange(Number(value))
                } else {
                  field.onChange(value === '' ? undefined : value)
                }
              }}
              placeholder={placeholder || `请选择${label}`}
              disabled={disabled}
              allowClear={allowClear}
              valueType={valueType}
              className="w-full"
            />
          </FormControl>
          {description && (
            <p className="text-xs text-gray-500">{description}</p>
          )}
          <FormMessage />
        </FormItem>
      )}
    />
  )
}