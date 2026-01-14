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
import { Textarea } from '@/components/ui/textarea'
import { Checkbox } from '@/components/ui/checkbox'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { DictSelect } from './DictSelect'
import { IconPicker } from './IconPicker'

/**
 * 通用文本输入字段
 */
interface TextFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  type?: 'text' | 'email' | 'password' | 'datetime-local'
  required?: boolean
  disabled?: boolean
  placeholder?: string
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
}: TextFieldProps<T> & { description?: string }) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="grid grid-cols-5 items-center gap-4">
          <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <div className="col-span-4">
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
          </div>
        </FormItem>
      )}
    />
  )
}

/**
 * 数字输入字段
 */
interface NumberFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
}

export function NumberField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder
}: NumberFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="grid grid-cols-5 items-center gap-4">
          <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <div className="col-span-4">
            <FormControl>
              <Input
                type="number"
                placeholder={placeholder || `请输入${label}`}
                disabled={disabled}
                className="w-full"
                value={field.value === null || field.value === undefined ? '' : field.value.toString()}
                onChange={(e) => {
                  const value = e.target.value
                  // 如果输入框为空，设置为 undefined；否则转换为数字
                  field.onChange(value === '' ? undefined : Number(value))
                }}
              />
            </FormControl>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}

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
}: TextareaFieldProps<T> & { description?: string }) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="grid grid-cols-5 items-start gap-4">
          <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium pt-2">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <div className="col-span-4">
            <FormControl>
              <Textarea
                placeholder={placeholder || `请输入${label}`}
                disabled={disabled}
                rows={rows}
                className="w-full"
                {...field}
              />
            </FormControl>
            {description && (
              <p className="text-xs text-gray-500">{description}</p>
            )}
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}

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
        <FormItem className="flex flex-row items-start space-x-3 space-y-0">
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
            <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
              {label}
              {required && <span className="text-red-500 text-xs">●</span>}
            </FormLabel>
            {description && (
              <p className="text-xs text-gray-500">{description}</p>
            )}
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}

/**
 * 通用选择字段
 */
export interface SelectOption {
  label: string
  value: string | number
  disabled?: boolean
}

interface SelectFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  options: SelectOption[]
  required?: boolean
  disabled?: boolean
  placeholder?: string
  allowClear?: boolean
  loading?: boolean
  emptyText?: string
}

export function SelectField<T extends FieldValues>({
  control,
  name,
  label,
  options,
  required = false,
  disabled = false,
  placeholder,
  allowClear = false,
  loading = false,
  emptyText = '暂无数据'
}: SelectFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="grid grid-cols-5 items-center gap-4">
          <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <div className="col-span-4">
            <FormControl>
              <Select
                value={field.value ? String(field.value) : undefined}
                onValueChange={(value) => {
                  if (value === '__clear__') {
                    field.onChange('')
                    return
                  }
                  
                  // 根据原始选项的值类型进行转换
                  const option = options.find(opt => String(opt.value) === value)
                  if (option) {
                    field.onChange(option.value)
                  } else {
                    field.onChange(value)
                  }
                }}
                disabled={disabled || loading}
              >
                <SelectTrigger className="w-full">
                  <SelectValue placeholder={loading ? '加载中...' : placeholder || `请选择${label}`} />
                </SelectTrigger>
                <SelectContent>
                  {/* 清空选项 */}
                  {allowClear && field.value && (
                    <SelectItem value="__clear__" className="text-gray-500">
                      清空选择
                    </SelectItem>
                  )}
                  
                  {/* 选项列表 */}
                  {options.map((option) => (
                    <SelectItem 
                      key={String(option.value)} 
                      value={String(option.value)}
                      disabled={option.disabled}
                    >
                      {option.label}
                    </SelectItem>
                  ))}
                  
                  {/* 空数据提示 */}
                  {options.length === 0 && !loading && (
                    <SelectItem value="__empty__" disabled className="text-gray-400">
                      {emptyText}
                    </SelectItem>
                  )}
                </SelectContent>
              </Select>
            </FormControl>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}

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
        <FormItem className="grid grid-cols-5 items-center gap-4">
          <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <div className="col-span-4">
            <FormControl>
              <IconPicker
                value={field.value}
                onChange={field.onChange}
                disabled={disabled}
                placeholder={placeholder || `请选择${label}`}
              />
            </FormControl>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}

/**
 * 字典选择字段
 */
interface DictSelectFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  dictCode: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  valueType?: 'string' | 'number'
  allowClear?: boolean
}

export function DictSelectField<T extends FieldValues>({
  control,
  name,
  label,
  dictCode,
  required = false,
  disabled = false,
  placeholder,
  valueType = 'string',
  allowClear = false
}: DictSelectFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="grid grid-cols-5 items-center gap-4">
          <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <div className="col-span-4">
            <FormControl>
              <DictSelect
                dictCode={dictCode}
                value={field.value}
                onValueChange={(value) => {
                  // 根据valueType转换值
                  if (valueType === 'number' && value !== '' && value !== undefined) {
                    const numValue = Number(value)
                    field.onChange(isNaN(numValue) ? value : numValue)
                  } else if (value === '') {
                    // 处理清空的情况
                    field.onChange(valueType === 'number' ? 0 : '')
                  } else {
                    field.onChange(value)
                  }
                }}
                placeholder={placeholder || `请选择${label}`}
                disabled={disabled}
                valueType={valueType}
                allowClear={allowClear}
                className="w-full"
              />
            </FormControl>
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}