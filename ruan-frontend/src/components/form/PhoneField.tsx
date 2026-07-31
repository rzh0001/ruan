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
 * 手机号输入字段
 */
interface PhoneFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  description?: string
}

export function PhoneField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder,
  description
}: PhoneFieldProps<T>) {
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
                  type="tel"
                  placeholder={placeholder || `请输入${label}`}
                  disabled={disabled}
                  className="w-full"
                  pattern="[0-9]{11}"
                  maxLength={11}
                  {...field}
                  onChange={(e) => {
                    // 只允许输入数字
                    const value = e.target.value.replace(/\D/g, '')
                    field.onChange(value)
                  }}
                />
              </FormControl>
            </div>
          </div>
          <div className="ml-28">
            <FormMessage />
            {description && (
              <p className="text-xs text-muted-foreground mt-1">{description}</p>
            )}
          </div>
        </FormItem>
      )}
    />
  )
}