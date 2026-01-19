'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, TextareaField, SelectField } from '@/components/form/fields'
import { DictSelectField } from '@/components/form/widgets'
#for(column : table.columns)
#if(column.name == 'status' || column.property.endsWith("Type") || column.property.endsWith("Status"))
import { COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
#break
#end
#end
import type { #(entityClassName), #(frontendComponentName)CreateDto, #(frontendComponentName)UpdateDto } from './#(frontendEntityName).types'

// 表单验证Schema
const #(frontendEntityName)Schema = z.object({
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
  #(column.property): #if(column.propertySimpleType == "String")z.string()#if(column.rawLength).max(#(column.rawLength), '#(processColumnComment(column.comment))长度不能超过#(column.rawLength)个字符')#end#if(column.nullable == 0).min(1, '#(processColumnComment(column.comment))不能为空')#else.optional()#end#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")z.number()#if(column.nullable == 0).min(1, '#(processColumnComment(column.comment))不能为空')#else.optional()#end#elseif(column.propertySimpleType == "LocalDateTime")z.string().optional()#else#if(column.nullable == 0)z.string().min(1, '#(processColumnComment(column.comment))不能为空')#elsez.string().optional()#end#end,
  #end
#end
})

type #(frontendComponentName)FormData = z.infer<typeof #(frontendEntityName)Schema>

interface #(frontendComponentName)FormProps {
  initialData?: #(entityClassName)
#if(isTreeMode)
  defaultParentId?: number
#end
  onSubmit: (data: #(frontendComponentName)CreateDto | #(frontendComponentName)UpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function #(frontendComponentName)Form({ 
  initialData, 
#if(isTreeMode)
  defaultParentId,
#end
  onSubmit, 
  onCancel, 
  loading = false 
}: #(frontendComponentName)FormProps) {
  const form = useForm<#(frontendComponentName)FormData>({
    resolver: zodResolver(#(frontendEntityName)Schema),
    defaultValues: {
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
    #if(column.property == "parentId" && isTreeMode)
      #(column.property): initialData?.#(column.property) || defaultParentId || 0,
    #else
      #(column.property): initialData?.#(column.property) #if(column.propertySimpleType == "String")|| ''#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")|| 0#elseif(column.propertySimpleType == "LocalDateTime")|| ''#else|| undefined#end,
    #end
  #end
#end
    },
  })

  const handleSubmit = (data: #(frontendComponentName)FormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as #(frontendComponentName)UpdateDto)
    } else {
      // 创建模式
      onSubmit(data as #(frontendComponentName)CreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
    #if(column.property.contains("remark") || column.property.contains("description"))
        <TextareaField
          control={form.control}
          name="#(column.property)"
          label="#(processColumnComment(column.comment))"#if(column.nullable == 0)
          required#end
          placeholder="请输入#(processColumnComment(column.comment))"
          rows={3}
          disabled={loading}
        />
    #elseif(column.property == "status")
        <DictSelectField
          control={form.control}
          name="#(column.property)"
          label="#(processColumnComment(column.comment))"#if(column.nullable == 0)
          required#end
          dictCode={COMMON_DICT_CODES.ENABLE_DISABLE}
          valueType="number"
          placeholder="请选择#(processColumnComment(column.comment))"
          disabled={loading}
        />
    #elseif(column.property.endsWith("Type") || column.property.endsWith("Status"))
        <SelectField
          control={form.control}
          name="#(column.property)"
          label="#(processColumnComment(column.comment))"#if(column.nullable == 0)
          required#end
          placeholder="请选择#(processColumnComment(column.comment))"
          disabled={loading}
          options={[
            { label: '选项1', value: 1 },
            { label: '选项2', value: 2 },
          ]}
        />
    #elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")
        <NumberField
          control={form.control}
          name="#(column.property)"
          label="#(processColumnComment(column.comment))"#if(column.nullable == 0)
          required#end
          placeholder="请输入#(processColumnComment(column.comment))"
          disabled={loading}
        />
    #elseif(column.propertySimpleType == "LocalDateTime")
        <TextField
          control={form.control}
          name="#(column.property)"
          label="#(processColumnComment(column.comment))"
          type="datetime-local"#if(column.nullable == 0)
          required#end
          placeholder="请选择#(processColumnComment(column.comment))"
          disabled={loading}
        />
    #else
        <TextField
          control={form.control}
          name="#(column.property)"
          label="#(processColumnComment(column.comment))"#if(column.nullable == 0)
          required#end
          placeholder="请输入#(processColumnComment(column.comment))"
          disabled={loading}
        />
    #end
  #end
#end

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}