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
 * 通用文本输入字段
 */
interface TextFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  type?: 'text' | 'email' | 'password' | 'datetime-local' | 'date' | 'url'
  required?: boolean
  disabled?: boolean
  placeholder?: string
  description?: string
}

export function TextField<T extends FieldValues>({
  control,
  name,
  label,
  type = 'text',
  required = false,
  disabled = false,
  placeholder,
  description
}: TextFieldProps<T>) {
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
              type={type}
              placeholder={placeholder || `请输入${label}`}
              disabled={disabled}
              className="w-full"
              {...field}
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