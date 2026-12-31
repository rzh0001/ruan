'use client'

import { useState } from 'react'
import Image from 'next/image'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'
import { X, Upload, Image as ImageIcon } from 'lucide-react'
import { cn } from '@/lib/utils'
import { FilePicker } from './FilePicker'

interface ImageUploadProps {
  value?: string
  onChange?: (value: string) => void
  disabled?: boolean
  placeholder?: string
  accept?: string
  maxSize?: number // MB
  className?: string
}

export function ImageUpload({
  value,
  onChange,
  disabled = false,
  placeholder = '上传图片',
  accept = 'image/*',
  maxSize = 5, // 5MB
  className
}: ImageUploadProps) {
  const [isUploading, setIsUploading] = useState(false)

  const handleFileSelect = (file: File) => {
    setIsUploading(true)
    const reader = new FileReader()
    reader.onload = (e) => {
      onChange?.(e.target?.result as string)
      setIsUploading(false)
    }
    reader.onerror = () => {
      toast.error('读取图片失败，请重试')
      setIsUploading(false)
    }
    reader.readAsDataURL(file)
  }

  return (
    <div className={cn('space-y-2', className)}>
      <FilePicker
        onSelect={([file]) => handleFileSelect(file)}
        accept={accept}
        maxSize={maxSize * 1024 * 1024}
        disabled={disabled || isUploading}
        validator={(file) => (file.type.startsWith('image/') ? true : '请选择图片文件')}
        ariaLabel="上传图片"
        className="block"
      >
        <div
          role="button"
          tabIndex={disabled || isUploading ? -1 : 0}
          aria-label="图片上传区域"
          onKeyDown={(event) => {
            if (event.key === 'Enter' || event.key === ' ') {
              event.preventDefault()
              event.currentTarget.click()
            }
          }}
          className={cn(
            'relative border-2 border-dashed p-6 transition-colors cursor-pointer',
            'border-border hover:border-foreground/30 group-data-[dragging=true]:border-primary group-data-[dragging=true]:bg-primary/5',
            (disabled || isUploading) && 'opacity-50 cursor-not-allowed',
            value && 'border-solid border-border'
          )}
        >
          {value ? (
            <div className="relative">
              <Image
                src={value}
                alt="上传的图片"
                width={400}
                height={200}
                className="max-w-full max-h-48 mx-auto object-contain"
                unoptimized
              />
              {!disabled && (
                <Button
                  type="button"
                  variant="destructive"
                  size="sm"
                  className="absolute top-2 right-2"
                  aria-label="移除图片"
                  onClick={(event) => {
                    event.stopPropagation()
                    onChange?.('')
                  }}
                >
                  <X className="h-4 w-4" />
                </Button>
              )}
            </div>
          ) : (
            <div className="text-center">
              <div className="mx-auto mb-4">
                {isUploading ? (
                  <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary mx-auto" />
                ) : (
                  <ImageIcon className="h-12 w-12 text-muted-foreground/60 mx-auto" />
                )}
              </div>
              <div className="text-sm text-muted-foreground">
                {isUploading ? (
                  <p>上传中...</p>
                ) : (
                  <>
                    <p className="font-medium">{placeholder}</p>
                    <p className="text-xs text-muted-foreground mt-1">
                      支持拖拽上传，文件大小不超过 {maxSize}MB
                    </p>
                  </>
                )}
              </div>
            </div>
          )}
        </div>

        {!value && !isUploading && (
          <div className="flex gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={disabled}
            >
              <Upload className="h-4 w-4 mr-2" />
              选择文件
            </Button>
          </div>
        )}
      </FilePicker>
    </div>
  )
}
