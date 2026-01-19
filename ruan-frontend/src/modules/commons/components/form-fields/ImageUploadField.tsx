'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import {
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { ImageUpload } from '../ImageUpload'

/**
 * 图片上传字段
 */
interface ImageUploadFieldProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  required?: boolean
  disabled?: boolean
  placeholder?: string
  accept?: string
  maxSize?: number
}

export function ImageUploadField<T extends FieldValues>({
  control,
  name,
  label,
  required = false,
  disabled = false,
  placeholder,
  accept = 'image/*',
  maxSize = 5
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
              placeholder={placeholder || `请上传${label}`}
              accept={accept}
              maxSize={maxSize}
            />
          </FormControl>
          <FormMessage />
        </FormItem>
      )}
    />
  )
}