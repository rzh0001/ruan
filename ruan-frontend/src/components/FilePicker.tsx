'use client'

import { useRef, useState, type ChangeEvent, type DragEvent, type MouseEvent, type ReactNode } from 'react'
import { toast } from 'sonner'
import { cn } from '@/lib/utils'

export interface FilePickerProps {
  onSelect: (files: File[]) => void
  /** 与原生 input accept 一致：MIME、image/* 或 .ext，逗号分隔 */
  accept?: string
  multiple?: boolean
  disabled?: boolean
  /** 单文件最大字节数；不传则不限制 */
  maxSize?: number
  /** 自定义校验：返回 true 通过，返回字符串作为错误提示 */
  validator?: (file: File) => string | true
  /** 是否启用拖拽选择，默认 true */
  dropzone?: boolean
  /** 点击容器是否触发文件选择，默认 true */
  triggerOnClick?: boolean
  ariaLabel?: string
  className?: string
  children: ReactNode
}

export interface FileValidationRule {
  accept?: string
  maxSize?: number
  validator?: (file: File) => string | true
}

/** 校验单个文件是否符合 accept / maxSize / 自定义规则，返回 true 或错误信息 */
export function validateSelectedFile(file: File, rules: FileValidationRule = {}): string | true {
  const { accept, maxSize, validator } = rules

  if (accept) {
    const patterns = accept.split(',').map((item) => item.trim().toLowerCase()).filter(Boolean)
    const name = file.name.toLowerCase()
    const mime = file.type.toLowerCase()
    const matched = patterns.some((pattern) => {
      if (pattern.startsWith('.')) return name.endsWith(pattern)
      if (pattern.endsWith('/*')) return mime.startsWith(pattern.slice(0, -1))
      return mime === pattern
    })
    if (!matched) {
      return `仅支持 ${accept} 格式的文件`
    }
  }

  if (maxSize !== undefined && file.size > maxSize) {
    const limitMB = maxSize / (1024 * 1024)
    return `文件大小不能超过 ${Number.isInteger(limitMB) ? limitMB : limitMB.toFixed(2)}MB`
  }

  return validator ? validator(file) : true
}

/** 统一的文件选择入口：隐藏原生 input、点击转发、拖拽、格式与大小校验 */
export function FilePicker({
  onSelect,
  accept,
  multiple = false,
  disabled = false,
  maxSize,
  validator,
  dropzone = true,
  triggerOnClick = true,
  ariaLabel,
  className,
  children,
}: FilePickerProps) {
  const inputRef = useRef<HTMLInputElement>(null)
  const [isDragging, setIsDragging] = useState(false)

  const handleFiles = (files: File[]) => {
    if (!files.length || disabled) return
    const valid: File[] = []
    for (const file of files) {
      const error = validateSelectedFile(file, { accept, maxSize, validator })
      if (error !== true) {
        toast.error(error)
        continue
      }
      valid.push(file)
    }
    if (valid.length) {
      onSelect(multiple ? valid : [valid[0]])
    }
  }

  const handleInputChange = (event: ChangeEvent<HTMLInputElement>) => {
    handleFiles(Array.from(event.target.files ?? []))
    // 重置 value，允许重复选择同一文件
    event.target.value = ''
  }

  // 点击容器及其子元素都会转发到隐藏 input；内部非选择类按钮需自行 stopPropagation
  const handleClick = (event: MouseEvent<HTMLDivElement>) => {
    if (!triggerOnClick || disabled || event.target === inputRef.current) return
    inputRef.current?.click()
  }

  const handleDragOver = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault()
    if (!disabled) setIsDragging(true)
  }

  const handleDragLeave = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault()
    if (event.currentTarget.contains(event.relatedTarget as Node | null)) return
    setIsDragging(false)
  }

  const handleDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault()
    setIsDragging(false)
    if (disabled) return
    handleFiles(Array.from(event.dataTransfer.files ?? []))
  }

  return (
    <div
      className={cn('group', className)}
      data-dragging={isDragging || undefined}
      onClick={handleClick}
      onDragOver={dropzone ? handleDragOver : undefined}
      onDragLeave={dropzone ? handleDragLeave : undefined}
      onDrop={dropzone ? handleDrop : undefined}
    >
      <input
        ref={inputRef}
        type="file"
        accept={accept}
        multiple={multiple}
        disabled={disabled}
        aria-label={ariaLabel}
        onChange={handleInputChange}
        className="hidden"
      />
      {children}
    </div>
  )
}
