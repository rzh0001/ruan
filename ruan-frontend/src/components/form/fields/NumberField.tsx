'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Input } from '@/components/ui/input'

/**
 * 数字输入字段
 */
interface NumberFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
}

export function NumberField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder
}: NumberFieldProps<T>) {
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
            <Input
              type="number"
              placeholder={placeholder || `请输入${label}`}
              disabled={disabled}
              className="w-full"
              value={field.value === null || field.value === undefined ? '' : field.value.toString()}
              onChange={(e) => {
                const value = e.target.value
                // 如果输入框为空，设置为 undefined；否则转换为数字
                field.onChange(value === '' ? undefined : Number(value))
              }}
            />
          </FormControl>
          <FormMessage />
        </FormItem>
      )}
    />
  )
}