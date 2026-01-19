'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { ImageUpload } from '@/modules/commons/components/ImageUpload'

/**
 * 图片上传字段
 */
interface ImageUploadFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  description?: string
  maxSize?: number
  accept?: string
}

export function ImageUploadField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  description,
  maxSize,
  accept
}: ImageUploadFieldProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className="space-y-2">
          <FormLabel className="flex items-center gap-1 text-sm font-medium">
            {label}
            {required && <span className="text-red-500 text-xs">●</span>}
          </FormLabel>
          <FormControl>
            <ImageUpload
              value={field.value}
              onChange={field.onChange}
              disabled={disabled}
              maxSize={maxSize}
              accept={accept}
            />
          </FormControl>
          {description && (
            <p className="text-xs text-gray-500">{description}</p>
          )}
          <FormMessage />
        </FormItem>
      )}
    />
  )
}