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
        <FormItem>
          <div className="flex items-center gap-4">
            <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
              {label}
            </FormLabel>
            <div className="flex-1 flex items-center gap-2">
              <span className="text-red-500 w-3 text-center shrink-0">
                {required ? '*' : ''}
              </span>
              <FormControl className="flex-1">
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
            </div>
          </div>
          <div className="ml-28">
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}