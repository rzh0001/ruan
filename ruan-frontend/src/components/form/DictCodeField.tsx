'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { DictCodePicker } from '@/components/DictCodePicker'

/**
 * 数据字典编码选择字段
 */
interface DictCodeFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  description?: string
  /** 表名，用于快速添加字典时生成字典编码 */
  tableName?: string
  /** 字段名，用于快速添加字典时生成字典编码 */
  fieldName?: string
  /** 字段显示名称，用于快速添加字典时生成字典名称 */
  fieldLabel?: string
}

export function DictCodeField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder,
  description,
  tableName,
  fieldName,
  fieldLabel
}: DictCodeFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="flex items-center gap-4">
          <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
            {label}
          </FormLabel>
          <div className="flex-1 flex items-center gap-2">
            <span className="text-red-500 w-3 text-center shrink-0">
              {required ? '*' : ''}
            </span>
            <div className="flex-1 relative">
              <FormControl>
                <DictCodePicker
                  value={field.value}
                  onChange={field.onChange}
                  disabled={disabled}
                  placeholder={placeholder || `请选择${label}`}
                  tableName={tableName}
                  fieldName={fieldName}
                  fieldLabel={fieldLabel}
                />
              </FormControl>
            </div>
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