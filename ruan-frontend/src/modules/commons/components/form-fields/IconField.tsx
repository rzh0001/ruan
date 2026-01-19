'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { IconPicker } from '../IconPicker'

/**
 * 图标选择字段
 */
interface IconFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
}

export function IconField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder
}: IconFieldProps<T>) {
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
            <IconPicker
              value={field.value}
              onChange={field.onChange}
              disabled={disabled}
              placeholder={placeholder || `请选择${label}`}
            />
          </FormControl>
          <FormMessage />
        </FormItem>
      )}
    />
  )
}