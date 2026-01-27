'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, TextareaField, PhoneField, DictSelectField } from '@/components/form'
import type { #(className), #(className)CreateDto, #(className)UpdateDto } from './#(entityName).types'

// 表单验证模式
const #(entityName)Schema = z.object({
#for(field : formFields)
  #(field.javaFieldName): #(generateZodValidation(field)),
#end
})

type #(className)FormData = z.infer<typeof #(entityName)Schema>

interface #(className)FormProps {
  initialData?: #(className)
  onSubmit: (data: #(className)CreateDto | #(className)UpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function #(className)Form({ initialData, onSubmit, onCancel, loading }: #(className)FormProps) {
  const form = useForm<#(className)FormData>({
    resolver: zodResolver(#(entityName)Schema),
    defaultValues: {
#for(field : formFields)
      #(field.javaFieldName): initialData?.#(field.javaFieldName) ?? #(getDefaultValue(field)),
#end
    },
  })

  const handleSubmit = (data: #(className)FormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as #(className)UpdateDto)
    } else {
      // 创建模式
      onSubmit(data as #(className)CreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
#for(field : formFields)
#if(field.formType == "textarea")
            <div className="lg:col-span-2">
              <TextareaField
                control={form.control}
                name="#(field.javaFieldName)"
                label="#(field.fieldLabel)"
                required={#if(field.isRequired == 1)true#else false#end}
                placeholder="请输入#(field.fieldLabel)"
                disabled={loading}
              />
            </div>
#elseif(field.dictCode)
            <DictSelectField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              dictCode="#(field.dictCode)"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "number" || field.javaType == "Integer" || field.javaType == "Long" || field.javaType == "Double" || field.javaType == "Float" || field.javaType == "BigDecimal")
            <NumberField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "phone")
            <PhoneField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "password")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="password"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "email")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="email"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "date" || field.javaType == "LocalDate")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="date"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "datetime" || field.javaType == "LocalDateTime")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="datetime-local"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#else
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              required={#if(field.isRequired == 1)true#else false#end}
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#end
#end
          </div>

          <div className="flex justify-end space-x-3 pt-6 border-t border-gray-200">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '保存中...' : (initialData ? '更新' : '创建')}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}