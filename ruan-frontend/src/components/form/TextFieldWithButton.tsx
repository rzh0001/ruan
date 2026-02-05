'use client'

import { Control, FieldPath, FieldValues } from 'react-hook-form'
import { FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'

interface TextFieldWithButtonProps<T extends FieldValues> {
  control: Control<T>
  name: FieldPath<T>
  label: string
  placeholder?: string
  disabled?: boolean
  required?: boolean
  buttonText: string
  onButtonClick: () => void
  buttonDisabled?: boolean
  className?: string
}

export function TextFieldWithButton<T extends FieldValues>({
  control,
  name,
  label,
  placeholder,
  disabled = false,
  required = false,
  buttonText,
  onButtonClick,
  buttonDisabled = false,
  className,
}: TextFieldWithButtonProps<T>) {
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FormItem className={`flex items-center gap-4 ${className || ''}`}>
          <FormLabel className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
            {label}
          </FormLabel>
          <div className="flex-1 flex items-center gap-2">
            <span className="text-red-500 w-3 text-center shrink-0">
              {required ? '*' : ''}
            </span>
            <div className="flex-1 flex gap-2">
              <FormControl>
                <Input
                  {...field}
                  placeholder={placeholder}
                  disabled={disabled}
                  className="flex-1"
                />
              </FormControl>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={onButtonClick}
                disabled={buttonDisabled}
                className="shrink-0"
              >
                {buttonText}
              </Button>
            </div>
          </div>
          <div className="ml-28">
            <FormMessage />
          </div>
        </FormItem>
      )}
    />
  )
}