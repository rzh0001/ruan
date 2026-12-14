'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import { FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useState } from 'react'
import { cn } from '@/lib/utils'

interface ColorFieldProps<
  TFieldValues extends FieldValues = FieldValues,
  TName extends FieldPath<TFieldValues> = FieldPath<TFieldValues>
> {
  control: Control<TFieldValues>
  name: TName
  label: string
  placeholder?: string
  required?: boolean
  disabled?: boolean
  className?: string
}

// 预设颜色
const PRESET_COLORS = [
  '#FF0000', '#FF4500', '#FFA500', '#FFD700', '#FFFF00', '#ADFF2F',
  '#00FF00', '#00FA9A', '#00FFFF', '#0080FF', '#0000FF', '#8A2BE2',
  '#FF00FF', '#FF1493', '#DC143C', '#B22222', '#8B0000', '#000000',
  '#696969', '#808080', '#A9A9A9', '#C0C0C0', '#D3D3D3', '#FFFFFF'
]

export function ColorField<
  TFieldValues extends FieldValues = FieldValues,
  TName extends FieldPath<TFieldValues> = FieldPath<TFieldValues>
>({
  control,
  name,
  label,
  placeholder = '请选择颜色',
  required = false,
  disabled = false,
  className
}: ColorFieldProps<TFieldValues, TName>) {
  const [isOpen, setIsOpen] = useState(false)

  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className={className}>
          <FormLabel className={cn(required && "after:content-['*'] after:text-red-500 after:ml-1")}>
            {label}
          </FormLabel>
          <FormControl>
            <div className="flex gap-2">
              {/* 颜色输入框 */}
              <div className="flex-1">
                <Input
                  {...field}
                  type="text"
                  placeholder={placeholder}
                  disabled={disabled}
                  className="pr-12"
                />
              </div>
              
              {/* 颜色预览和选择器 */}
              <Popover open={isOpen} onOpenChange={setIsOpen}>
                <PopoverTrigger asChild>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={disabled}
                    className="w-12 h-10 p-0 border-2"
                    style={{ backgroundColor: field.value || '#ffffff' }}
                  >
                    <span className="sr-only">选择颜色</span>
                  </Button>
                </PopoverTrigger>
                <PopoverContent className="w-64 p-4" align="end">
                  <div className="space-y-4">
                    {/* 颜色输入 */}
                    <div>
                      <label className="text-sm font-medium mb-2 block">颜色值</label>
                      <Input
                        type="color"
                        value={field.value || '#ffffff'}
                        onChange={(e) => field.onChange(e.target.value)}
                        className="w-full h-10"
                      />
                    </div>
                    
                    {/* 十六进制输入 */}
                    <div>
                      <label className="text-sm font-medium mb-2 block">十六进制</label>
                      <Input
                        type="text"
                        value={field.value || ''}
                        onChange={(e) => field.onChange(e.target.value)}
                        placeholder="#FF0000"
                        className="font-mono"
                      />
                    </div>
                    
                    {/* 预设颜色 */}
                    <div>
                      <label className="text-sm font-medium mb-2 block">预设颜色</label>
                      <div className="grid grid-cols-6 gap-2">
                        {PRESET_COLORS.map((color) => (
                          <button
                            key={color}
                            type="button"
                            className={cn(
                              "w-8 h-8 rounded-(--radius-ui-sm) border-2 hover:scale-110 transition-transform",
                              field.value === color ? "border-foreground ring-2 ring-muted-foreground" : "border-border"
                            )}
                            style={{ backgroundColor: color }}
                            onClick={() => {
                              field.onChange(color)
                              setIsOpen(false)
                            }}
                            title={color}
                          />
                        ))}
                      </div>
                    </div>
                    
                    {/* 清除按钮 */}
                    <div className="flex justify-between pt-2">
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() => {
                          field.onChange('')
                          setIsOpen(false)
                        }}
                      >
                        清除
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        onClick={() => setIsOpen(false)}
                      >
                        确定
                      </Button>
                    </div>
                  </div>
                </PopoverContent>
              </Popover>
            </div>
          </FormControl>
          <FormMessage />
        </FormItem>
      )}
    />
  )
}