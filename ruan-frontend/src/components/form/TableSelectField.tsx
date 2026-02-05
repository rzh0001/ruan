'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import { ComboboxField } from './ComboboxField'
import { type ComboboxOption } from '@/components/ui/combobox'
import { Database } from 'lucide-react'
import React from 'react'

/**
 * 表选择选项
 */
export interface TableSelectOption {
  tableName: string
  tableComment?: string
  tableType?: string
  schemaName?: string
}

interface TableSelectFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  tables: TableSelectOption[]
  required?: boolean
  disabled?: boolean
  placeholder?: string
  allowClear?: boolean
  loading?: boolean
  emptyText?: string
  description?: string
}

export function TableSelectField<T extends FieldValues>({
  control,
  name,
  label,
  tables,
  required = false,
  disabled = false,
  placeholder,
  allowClear = true,
  loading = false,
  emptyText = '暂无表数据',
  description
}: TableSelectFieldProps<T>) {
  
  // 转换表选项为 Combobox 选项
  const comboboxOptions: ComboboxOption[] = React.useMemo(() => {
    return tables.map((table) => {
      // 构建显示标签，只显示表名和注释信息
      const label = table.tableComment 
        ? `${table.tableName} - ${table.tableComment}`
        : table.tableName
      
      return {
        value: table.tableName,
        label: label,
        disabled: false
      }
    })
  }, [tables])

  return (
    <ComboboxField
      control={control}
      name={name}
      label={label}
      options={comboboxOptions}
      required={required}
      disabled={disabled}
      placeholder={placeholder}
      searchPlaceholder="搜索表名..."
      allowClear={allowClear}
      loading={loading}
      emptyText={emptyText}
      description={description}
      icon={<Database className="w-4 h-4" />}
    />
  )
}