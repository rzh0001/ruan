"use client"

import * as React from "react"
import {
  SelectWithClearIcon,
  SelectWithClearIconContent,
  SelectWithClearIconItem,
  SelectWithClearIconTrigger,
  SelectWithClearIconValue,
} from "@/components/ui/select-with-clear-icon"

interface Option {
  value: string
  label: string
  disabled?: boolean
}

interface SelectWithClearIconProps {
  value?: string
  onValueChange?: (value: string | undefined) => void
  placeholder?: string
  options: Option[]
  disabled?: boolean
  className?: string
  size?: "sm" | "default"
}

/**
 * 带清除图标的选择控件
 * - 未选中时显示下拉图标
 * - 选中时显示删除图标，点击可清除选择
 */
export function SelectWithClearIconComponent({
  value,
  onValueChange,
  placeholder = "请选择...",
  options,
  disabled = false,
  className,
  size = "default"
}: SelectWithClearIconProps) {
  const hasValue = Boolean(value && value !== "" && value !== undefined)

  const handleClear = () => {
    onValueChange?.(undefined)
  }

  const handleValueChange = (newValue: string) => {
    // 如果新值是空字符串，转换为 undefined
    onValueChange?.(newValue === "" ? undefined : newValue)
  }

  // 确保传给 Radix UI 的值是正确的
  const selectValue = hasValue ? value : ""

  return (
    <SelectWithClearIcon
      value={selectValue}
      onValueChange={handleValueChange}
      disabled={disabled}
    >
      <SelectWithClearIconTrigger
        className={className}
        hasValue={hasValue}
        onClear={handleClear}
      >
        <SelectWithClearIconValue placeholder={placeholder} />
      </SelectWithClearIconTrigger>
      <SelectWithClearIconContent>
        {options.map((option) => (
          <SelectWithClearIconItem
            key={option.value}
            value={option.value}
            disabled={option.disabled}
          >
            {option.label}
          </SelectWithClearIconItem>
        ))}
      </SelectWithClearIconContent>
    </SelectWithClearIcon>
  )
}

export default SelectWithClearIconComponent