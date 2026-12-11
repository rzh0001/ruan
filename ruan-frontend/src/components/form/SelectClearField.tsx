'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import {
  SelectClear,
  SelectClearContent,
  SelectClearItem,
  SelectClearTrigger,
  SelectClearValue,
} from '@/components/ui/select-clear'
import {
  CLEAR_NONE_VALUE,
  fromItemValue,
  isClearValue,
  toItemValue,
  type SelectClearOption,
} from './select-clear-codec'

export type { SelectClearOption } from './select-clear-codec'

interface SelectClearFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  options: SelectClearOption[]
  required?: boolean
  disabled?: boolean
  placeholder?: string
  loading?: boolean
  emptyText?: string
}

/**
 * 基于新的SelectClear组件的表单字段
 */
export function SelectClearField<T extends FieldValues>({
  control,
  name,
  label,
  options,
  required = false,
  disabled = false,
  placeholder,
  loading = false,
  emptyText = '暂无数据'
}: SelectClearFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => {
        const filled = field.value !== null && field.value !== undefined && field.value !== ""
        // 表单为空时：若存在"空值选项"（如顶级节点），用哨兵让 Radix 显示其 label；
        // 否则退回空串以显示 placeholder。
        const rootValue = filled ? toItemValue(field.value)
          : options.some(opt => opt.value === '' || opt.value === null || opt.value === undefined)
            ? CLEAR_NONE_VALUE
            : ""
        // 显示态与 X 按钮保持一致：哨兵渲染出"顶级节点"时视为有值，显示清除按钮；
        // 点击 X 写回空串（表单层空值约定），与选中"顶级节点"结果一致。
        const hasValue = rootValue !== ""

        return (
          <FormItem>
            <div className="flex items-center gap-4">
              <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
                {label}
              </FormLabel>
              <div className="flex-1 flex items-center gap-2">
                <span className="text-red-500 w-3 text-center shrink-0">
                  {required ? '*' : ''}
                </span>
                <div className="flex-1">
                  <FormControl>
                    <SelectClear
                      value={rootValue}
                      onValueChange={(value) => {
                        if (isClearValue(value)) {
                          // 选中"顶级节点/空值选项"或清空 → 写回空串（表单层统一约定）
                          field.onChange("")
                          return
                        }
                        // 剥离命名空间前缀，并按原始选项还原类型（number/string）
                        field.onChange(fromItemValue(value, options))
                      }}
                      disabled={disabled || loading}
                    >
                      <SelectClearTrigger
                        className="w-full"
                        hasValue={hasValue}
                        onClear={() => field.onChange("")}
                      >
                        <SelectClearValue placeholder={loading ? '加载中...' : placeholder || `请选择${label}`} />
                      </SelectClearTrigger>
                      <SelectClearContent>
                        {/* 选项列表：空值选项用哨兵渲染，避免 Radix 抛错 */}
                        {options.map((option) => (
                          <SelectClearItem
                            key={toItemValue(option.value)}
                            value={toItemValue(option.value)}
                            disabled={option.disabled}
                          >
                            {option.label}
                          </SelectClearItem>
                        ))}

                        {/* 空数据提示 */}
                        {options.length === 0 && !loading && (
                          <SelectClearItem value="__empty__" disabled className="text-muted-foreground/60">
                            {emptyText}
                          </SelectClearItem>
                        )}
                      </SelectClearContent>
                    </SelectClear>
                  </FormControl>
                </div>
              </div>
            </div>
            <div className="ml-28">
              <FormMessage />
            </div>
          </FormItem>
        )
      }}
    />
  )
}

export default SelectClearField
