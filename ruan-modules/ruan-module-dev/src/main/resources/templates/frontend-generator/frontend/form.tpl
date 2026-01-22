'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectField, TextareaField, PhoneField } from '@/components/form/fields'
#if(dictFields && dictFields.size() > 0)
import { DictSelectField } from '@/components/form/widgets'
#end
import type { #(className), #(className)CreateDto, #(className)UpdateDto } from './#(entityName).types'

// 表单验证模式
const #(entityName)Schema = z.object({
#for(field : formFields)
#if(!field.isPrimaryKey)
  #(field.javaFieldName): #(generateZodValidation(field)),
#end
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
#if(!field.isPrimaryKey)
      #(field.javaFieldName): initialData?.#(field.javaFieldName) ?? #(getDefaultValue(field)),
#end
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
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
#for(field : formFields)
#if(!field.isPrimaryKey)
#if(field.formType == "textarea")
          <div className="md:col-span-2">
            <TextareaField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              required={#if(field.isRequired == 1)true#{else}false#end}
              placeholder="#(field.placeholder)"
              disabled={loading}
            />
          </div>
#elseif(field.formType == "select" && field.dictCode)
          <DictSelectField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            dictCode="#(field.dictCode)"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="请选择#(field.fieldLabel)"
            disabled={loading}
          />
#elseif(field.formType == "number")
          <NumberField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#elseif(field.formType == "phone")
          <PhoneField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#elseif(field.formType == "password")
          <TextField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            type="password"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#elseif(field.formType == "email")
          <TextField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            type="email"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#elseif(field.formType == "date")
          <TextField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            type="date"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#elseif(field.formType == "datetime")
          <TextField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            type="datetime-local"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#else
          <TextField
            control={form.control}
            name="#(field.javaFieldName)"
            label="#(field.fieldLabel)"
            required={#if(field.isRequired == 1)true#{else}false#end}
            placeholder="#(field.placeholder)"
            disabled={loading}
          />
#end
#end
#end
        </div>

        <div className="flex justify-end space-x-2 pt-6 border-t border-gray-200">
          {onCancel && (
            <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
              取消
            </Button>
          )}
          <Button type="submit" disabled={loading} size="lg">
            {loading ? '保存中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}