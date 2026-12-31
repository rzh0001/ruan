'use client'

import { useState } from 'react'
import { Loader2, Upload } from 'lucide-react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { FilePicker } from './FilePicker'

export interface FileUploadProps {
  /** 选择文件后立即执行上传；抛出异常视为失败 */
  onUpload: (file: File) => Promise<unknown> | unknown
  accept?: string
  /** 单文件最大字节数；不传则不限制 */
  maxSize?: number
  disabled?: boolean
  /** button：行内紧凑按钮；dropzone：虚线拖拽区，默认 dropzone */
  variant?: 'button' | 'dropzone'
  buttonLabel?: string
  placeholder?: string
  ariaLabel?: string
  className?: string
  /** 上传失败时是否跳过组件内置错误提示（调用方已有统一提示时开启） */
  silentError?: boolean
  onSuccess?: (result: unknown, file: File) => void
}

/** 通用文件上传组件：选择文件即上传，内置格式/大小校验与上传中状态 */
export function FileUpload({
  onUpload,
  accept,
  maxSize,
  disabled = false,
  variant = 'dropzone',
  buttonLabel = '选择文件',
  placeholder = '点击选择文件或拖拽文件到此处',
  ariaLabel = '上传文件',
  className,
  silentError = false,
  onSuccess,
}: FileUploadProps) {
  const [uploading, setUploading] = useState(false)
  const isDisabled = disabled || uploading

  const handleSelect = async (files: File[]) => {
    const file = files[0]
    if (!file) return
    setUploading(true)
    try {
      const result = await onUpload(file)
      onSuccess?.(result, file)
    } catch (error) {
      if (!silentError) {
        toast.error(error instanceof Error ? error.message : '上传失败')
      }
    } finally {
      setUploading(false)
    }
  }

  if (variant === 'button') {
    return (
      <FilePicker
        onSelect={(files) => void handleSelect(files)}
        accept={accept}
        maxSize={maxSize}
        disabled={isDisabled}
        dropzone={false}
        className="inline-flex"
      >
        <Button
          type="button"
          variant="outline"
          size="sm"
          className={cn('h-8 text-xs', className)}
          disabled={isDisabled}
          aria-label={ariaLabel}
        >
          {uploading ? (
            <Loader2 className="mr-1.5 size-3.5 animate-spin" />
          ) : (
            <Upload className="mr-1.5 size-3.5" />
          )}
          {uploading ? '上传中...' : buttonLabel}
        </Button>
      </FilePicker>
    )
  }

  return (
    <FilePicker
      onSelect={(files) => void handleSelect(files)}
      accept={accept}
      maxSize={maxSize}
      disabled={isDisabled}
      className="block"
    >
      <div
        role="button"
        tabIndex={isDisabled ? -1 : 0}
        aria-label={ariaLabel}
        aria-disabled={isDisabled}
        onKeyDown={(event) => {
          if (event.key === 'Enter' || event.key === ' ') {
            event.preventDefault()
            event.currentTarget.click()
          }
        }}
        className={cn(
          'relative flex flex-col items-center justify-center border-2 border-dashed p-6 transition-colors cursor-pointer',
          'border-border hover:border-foreground/30 group-data-[dragging=true]:border-primary group-data-[dragging=true]:bg-primary/5',
          isDisabled && 'opacity-50 cursor-not-allowed',
          className
        )}
      >
        {uploading ? (
          <Loader2 className="mb-2 size-10 animate-spin text-primary" />
        ) : (
          <Upload className="mb-2 size-10 text-muted-foreground/60" />
        )}
        <p className="text-sm text-muted-foreground">
          {uploading ? '上传中...' : placeholder}
        </p>
        {maxSize !== undefined && (
          <p className="mt-1 text-xs text-muted-foreground">
            文件大小不超过 {Number.isInteger(maxSize / (1024 * 1024)) ? maxSize / (1024 * 1024) : (maxSize / (1024 * 1024)).toFixed(2)}MB
          </p>
        )}
      </div>
    </FilePicker>
  )
}
