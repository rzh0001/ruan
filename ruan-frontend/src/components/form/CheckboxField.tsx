'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Checkbox } from '@/components/ui/checkbox'

/**
 * 复选框字段
 */
interface CheckboxFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  description?: string
}

export function CheckboxField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  description
}: CheckboxFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="flex flex-row items-center space-x-2 space-y-0">
          <FormControl>
            <Checkbox
              checked={field.value === 1 || field.value === true}
              onCheckedChange={(checked) => {
                // 将布尔值转换为数字：true -> 1, false -> 0
                field.onChange(checked ? 1 : 0)
              }}
              disabled={disabled}
            />
          </FormControl>
          <div className="space-y-1 leading-none">
            <FormLabel className="flex items-center gap-1 text-sm font-medium relative">
              {required && <span className="text-red-500 mr-1">*</span>}
              {label}
            </FormLabel>
            {description && (
              <p className="text-xs text-muted-foreground">{description}</p>
            )}
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}