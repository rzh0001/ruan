'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Textarea } from '@/components/ui/textarea'

/**
 * 文本域字段
 */
interface TextareaFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  rows?: number
  description?: string
}

export function TextareaField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder,
  rows = 3,
  description
}: TextareaFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="flex items-start gap-4">
          <FormLabel className="text-center text-sm font-medium w-24 flex-shrink-0 pt-2 flex items-center justify-center">
            {label}
          </FormLabel>
          <div className="flex-1 flex items-start gap-2">
            <span className="text-red-500 w-3 text-center flex-shrink-0 pt-2">
              {required ? '*' : ''}
            </span>
            <div className="flex-1">
              <FormControl>
              <Textarea
                placeholder={placeholder || `请输入${label}`}
                disabled={disabled}
                rows={rows}
                className="w-full"
                {...field}
              />
              </FormControl>
              <FormMessage />
              {description && (
                <p className="text-xs text-gray-500 mt-1">{description}</p>
              )}
            </div>
          </div>
        </FormItem>
      )}
    />
  )
}