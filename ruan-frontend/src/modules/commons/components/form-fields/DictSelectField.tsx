'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { DictSelect } from '../DictSelect'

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
  valueType?: 'string' | 'number'
  allowClear?: boolean
}

export function DictSelectField<T extends FieldValues>({
  control,
  name,
  label,
  dictCode,
  required = false,
  disabled = false,
  placeholder,
  valueType = 'string',
  allowClear = false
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
                // 根据valueType转换值
                if (valueType === 'number' && value !== '' && value !== undefined) {
                  const numValue = Number(value)
                  field.onChange(isNaN(numValue) ? value : numValue)
                } else if (value === '') {
                  // 处理清空的情况
                  field.onChange(valueType === 'number' ? 0 : '')
                } else {
                  field.onChange(value)
                }
              }}
              placeholder={placeholder || `请选择${label}`}
              disabled={disabled}
              valueType={valueType}
              allowClear={allowClear}
              className="w-full"
            />
          </FormControl>
          <FormMessage />
        </FormItem>
      )}
    />
  )
}