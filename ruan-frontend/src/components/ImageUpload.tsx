'use client'

import { useState, useRef } from 'react'
import Image from 'next/image'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { X, Upload, Image as ImageIcon } from 'lucide-react'
import { cn } from '@/lib/utils'
import { toast } from 'sonner'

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
  const [isDragging, setIsDragging] = useState(false)
  const [isUploading, setIsUploading] = useState(false)
  const fileInputRef = useRef<HTMLInputElement>(null)

  const handleFileSelect = async (file: File) => {
    if (!file) return

    // 检查文件类型
    if (!file.type.startsWith('image/')) {
      toast.error('请选择图片文件')
      return
    }

    // 检查文件大小
    if (file.size > maxSize * 1024 * 1024) {
      toast.error(`文件大小不能超过 ${maxSize}MB`)
      return
    }

    setIsUploading(true)

    try {
      // 这里应该调用实际的上传API
      // 目前使用本地预览
      const reader = new FileReader()
      reader.onload = (e) => {
        const result = e.target?.result as string
        onChange?.(result)
        setIsUploading(false)
      }
      reader.readAsDataURL(file)
    } catch (error) {
      console.error('上传失败:', error)
      toast.error('上传失败，请重试')
      setIsUploading(false)
    }
  }

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (file) {
      handleFileSelect(file)
    }
  }

  const handleDragOver = (e: React.DragEvent) => {
    e.preventDefault()
    if (!disabled) {
      setIsDragging(true)
    }
  }

  const handleDragLeave = (e: React.DragEvent) => {
    e.preventDefault()
    setIsDragging(false)
  }

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault()
    setIsDragging(false)
    
    if (disabled) return

    const file = e.dataTransfer.files?.[0]
    if (file) {
      handleFileSelect(file)
    }
  }

  const handleRemove = () => {
    onChange?.('')
    if (fileInputRef.current) {
      fileInputRef.current.value = ''
    }
  }

  const handleClick = () => {
    if (!disabled) {
      fileInputRef.current?.click()
    }
  }

  return (
    <div className={cn('space-y-2', className)}>
      {/* 隐藏的文件输入 */}
      <Input
        ref={fileInputRef}
        type="file"
        accept={accept}
        onChange={handleInputChange}
        className="hidden"
        disabled={disabled}
      />

      {/* 上传区域 */}
      <div
        className={cn(
          'relative border-2 border-dashed p-6 transition-colors cursor-pointer',
          isDragging && 'border-primary bg-primary/5',
          !isDragging && 'border-border hover:border-foreground/30',
          disabled && 'opacity-50 cursor-not-allowed',
          value && 'border-solid border-border'
        )}
        onDragOver={handleDragOver}
        onDragLeave={handleDragLeave}
        onDrop={handleDrop}
        onClick={handleClick}
      >
        {value ? (
          // 显示已上传的图片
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
                onClick={(e) => {
                  e.stopPropagation()
                  handleRemove()
                }}
              >
                <X className="h-4 w-4" />
              </Button>
            )}
          </div>
        ) : (
          // 显示上传提示
          <div className="text-center">
            <div className="mx-auto mb-4">
              {isUploading ? (
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary mx-auto"></div>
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

      {/* 操作按钮 */}
      {!value && !isUploading && (
        <div className="flex gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={handleClick}
            disabled={disabled}
          >
            <Upload className="h-4 w-4 mr-2" />
            选择文件
          </Button>
        </div>
      )}
    </div>
  )
}