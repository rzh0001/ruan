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
import { useDictData } from '@/hooks/useDictData'

/**
 * 基于新SelectClear组件的字典选择字段
 * 专门用于字典数据的选择，具有可靠的清空功能
 */
interface DictClearFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  dictCode: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  valueType?: 'string' | 'number'
  description?: string
}

export function DictClearField<T extends FieldValues>({
  control,
  name,
  label,
  dictCode,
  required = false,
  disabled = false,
  placeholder,
  valueType = 'string',
  description
}: DictClearFieldProps<T>) {
  // 获取字典数据
  const { data: dictItems, isLoading: loading, error } = useDictData(dictCode)

  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => {
        // 判断是否有值
        const hasValue = field.value !== null && field.value !== undefined && field.value !== ""
        
        // 格式化显示值
        const formatValue = (val: string | number | undefined) => {
          if (val === undefined || val === null || val === '') {
            return ''
          }
          return String(val)
        }

        // 处理值变化
        const handleValueChange = (selectedValue: string) => {
          if (selectedValue === '' || selectedValue === '__empty__') {
            // 清空情况
            if (valueType === 'number') {
              field.onChange(undefined)
            } else {
              field.onChange('')
            }
            return
          }
          
          // 根据valueType转换值类型
          if (valueType === 'number') {
            const numValue = Number(selectedValue)
            field.onChange(isNaN(numValue) ? undefined : numValue)
          } else {
            field.onChange(selectedValue)
          }
        }

        // 处理清空
        const handleClear = () => {
          if (valueType === 'number') {
            field.onChange(undefined)
          } else {
            field.onChange('')
          }
        }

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
                      value={formatValue(field.value)}
                      onValueChange={handleValueChange}
                      disabled={disabled || loading}
                    >
                      <SelectClearTrigger
                        className="w-full"
                        hasValue={hasValue}
                        onClear={handleClear}
                      >
                        <SelectClearValue 
                          placeholder={
                            loading ? '加载中...' : 
                            error ? '加载失败' : 
                            placeholder || `请选择${label}`
                          } 
                        />
                      </SelectClearTrigger>
                      <SelectClearContent>
                        {/* 字典选项 */}
                        {dictItems?.map((item) => (
                          <SelectClearItem key={item.dictValue} value={item.dictValue}>
                            {item.dictLabel}
                          </SelectClearItem>
                        ))}
                        
                        {/* 空数据提示 */}
                        {(!dictItems || dictItems.length === 0) && !loading && (
                          <SelectClearItem value="__empty__" disabled className="text-muted-foreground/60">
                            暂无数据
                          </SelectClearItem>
                        )}
                      </SelectClearContent>
                    </SelectClear>
                  </FormControl>
                  {description && (
                    <p className="text-xs text-muted-foreground mt-1">{description}</p>
                  )}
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