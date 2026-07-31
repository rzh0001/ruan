'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Combobox, type ComboboxOption } from '@/components/ui/combobox'
import React from 'react'

interface ComboboxFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  options: ComboboxOption[]
  required?: boolean
  disabled?: boolean
  placeholder?: string
  searchPlaceholder?: string
  allowClear?: boolean
  loading?: boolean
  emptyText?: string
  description?: string
  icon?: React.ReactNode
}

export function ComboboxField<T extends FieldValues>({
  control,
  name,
  label,
  options,
  required = false,
  disabled = false,
  placeholder,
  searchPlaceholder = '搜索...',
  allowClear = true,
  loading = false,
  emptyText = '暂无数据',
  description,
  icon
}: ComboboxFieldProps<T>) {
  
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="flex items-center gap-4">
          <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
            {icon && <span className="mr-1">{icon}</span>}
            {label}
          </FormLabel>
          <div className="flex-1 flex items-center gap-2">
            <span className="text-red-500 w-3 text-center shrink-0">
              {required ? '*' : ''}
            </span>
            <div className="flex-1">
              <FormControl>
                <Combobox
                  options={options}
                  value={field.value || undefined}
                  onValueChange={(value) => {
                    field.onChange(value || "")
                  }}
                  placeholder={loading ? '加载中...' : placeholder || `请选择${label}`}
                  searchPlaceholder={searchPlaceholder}
                  emptyText={loading ? '加载中...' : emptyText}
                  disabled={disabled || loading}
                  allowClear={allowClear && !required}
                  className="w-full"
                />
              </FormControl>
              {description && (
                <p className="text-xs text-muted-foreground mt-1">{description}</p>
              )}
            </div>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}