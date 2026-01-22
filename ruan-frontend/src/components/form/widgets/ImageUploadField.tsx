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
        <FormItem className="grid grid-cols-4 items-center gap-4">
          <FormLabel className="text-center text-sm font-medium w-24 flex-shrink-0 flex items-center justify-center">
            {label}
          </FormLabel>
          <div className="flex-1 flex items-center gap-2">
            <span className="text-red-500 w-3 text-center flex-shrink-0">
              {required ? '*' : ''}
            </span>
            <FormControl className="flex-1">
              <ImageUpload
                value={field.value}
                onChange={field.onChange}
                disabled={disabled}
                maxSize={maxSize}
                accept={accept}
              />
            </FormControl>
            <FormMessage />
            {description && (
              <p className="text-xs text-gray-500 mt-1">{description}</p>
            )}
          </div>
        </FormItem>
      )}
    />
  )
}