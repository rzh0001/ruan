'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { IconPicker } from '@/components/IconPicker'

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
  description?: string
}

export function IconField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder,
  description
}: IconFieldProps<T>) {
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
            <div className="flex-1 flex items-center gap-2 min-w-0">
              <span className="text-red-500 w-3 text-center shrink-0">
                {required ? '*' : ''}
              </span>
              <div className="flex-1">
                <FormControl>
                  <IconPicker
                    value={field.value}
                    onChange={field.onChange}
                    disabled={disabled}
                    placeholder={placeholder || `请选择${label}`}
                  />
                </FormControl>
              </div>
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