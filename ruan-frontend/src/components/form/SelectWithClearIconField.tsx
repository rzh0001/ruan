"use client"

import * as React from "react"
import { SelectWithClearIconComponent } from "@/components/SelectWithClearIcon"
import { Label } from "@/components/ui/label"
import { cn } from "@/lib/utils"

interface Option {
  value: string
  label: string
  disabled?: boolean
}

interface SelectWithClearIconFieldProps {
  label?: string
  value?: string
  onValueChange?: (value: string | undefined) => void
  placeholder?: string
  options: Option[]
  disabled?: boolean
  required?: boolean
  error?: string
  className?: string
  size?: "sm" | "default"
  description?: string
}

/**
 * 表单中使用的带清除图标的选择字段
 */
export function SelectWithClearIconField({
  label,
  value,
  onValueChange,
  placeholder = "请选择...",
  options,
  disabled = false,
  required = false,
  error,
  className,
  size = "default",
  description
}: SelectWithClearIconFieldProps) {
  return (
    <div className={cn("space-y-2", className)}>
      {label && (
        <Label className="text-sm font-medium">
          {label}
          {required && <span className="text-destructive ml-1">*</span>}
        </Label>
      )}
      
      <SelectWithClearIconComponent
        value={value}
        onValueChange={onValueChange}
        placeholder={placeholder}
        options={options}
        disabled={disabled}
        size={size}
        className={cn(
          error && "border-destructive focus:ring-destructive"
        )}
      />
      
      {description && (
        <p className="text-xs text-muted-foreground">{description}</p>
      )}
      
      {error && (
        <p className="text-xs text-destructive">{error}</p>
      )}
    </div>
  )
}

export default SelectWithClearIconField