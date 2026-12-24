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
import { PasswordInput } from '@/components/ui/password-input'
import { DateTimePicker } from '@/components/ui/date-time-picker'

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
  fullWidth?: boolean // 是否跨列显示
}

export function TextField<T extends FieldValues>({
  control,
  name,
  label,
  type = 'text',
  required = false,
  disabled = false,
  placeholder,
  description,
  fullWidth = false
}: TextFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className={fullWidth ? "md:col-span-2" : ""}>
          <div className="flex items-center gap-4">
            <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
              {label}
            </FormLabel>
            <div className="flex-1 flex items-center gap-2">
              <span className="text-red-500 w-3 text-center shrink-0">
                {required ? '*' : ''}
              </span>
              <FormControl className="flex-1">
                {type === 'password' ? (
                  <PasswordInput
                    placeholder={placeholder || `请输入${label}`}
                    disabled={disabled}
                    className="w-full"
                    {...field}
                  />
                ) : type === 'datetime-local' || type === 'date' ? (
                  <DateTimePicker
                    type={type}
                    placeholder={placeholder || `请输入${label}`}
                    disabled={disabled}
                    className="w-full"
                    {...field}
                  />
                ) : (
                  <Input
                    type={type}
                    placeholder={placeholder || `请输入${label}`}
                    disabled={disabled}
                    className="w-full"
                    {...field}
                  />
                )}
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
