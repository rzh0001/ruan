'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { #(entityClassName), #(entityClassName)CreateDto, #(entityClassName)UpdateDto } from './#(entityName).types'

// 表单验证Schema
const #(entityName)Schema = z.object({
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
  #(column.property): #if(column.propertySimpleType == "String")z.string()#if(column.rawLength).max(#(column.rawLength), '#(processColumnComment(column.comment))长度不能超过#(column.rawLength)个字符')#end#if(column.nullable == 0).min(1, '#(processColumnComment(column.comment))不能为空')#else.optional()#end#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")z.number()#if(column.nullable == 0).min(1, '#(processColumnComment(column.comment))不能为空')#else.optional()#end#else#if(column.nullable == 0)z.string().min(1, '#(processColumnComment(column.comment))不能为空')#else.string().optional()#end#end,
  #end
#end
})

type #(entityClassName)FormData = z.infer<typeof #(entityName)Schema>

interface #(entityClassName)FormProps {
  initialData?: #(entityClassName)
  onSubmit: (data: #(entityClassName)CreateDto | #(entityClassName)UpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function #(entityClassName)Form({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false 
}: #(entityClassName)FormProps) {
  const form = useForm<#(entityClassName)FormData>({
    resolver: zodResolver(#(entityName)Schema),
    defaultValues: {
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
      #(column.property): initialData?.#(column.property) #if(column.propertySimpleType == "String")|| ''#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")|| 0#else|| undefined#end,
  #end
#end
    },
  })

  const handleSubmit = (data: #(entityClassName)FormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as #(entityClassName)UpdateDto)
    } else {
      // 创建模式
      onSubmit(data as #(entityClassName)CreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4">
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
        <FormField
          control={form.control}
          name="#(column.property)"
          render={({ field }) => (
            <FormItem>
              <FormLabel>#(processColumnComment(column.comment))</FormLabel>
              <FormControl>
    #if(column.property == "status")
                <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                  <SelectTrigger>
                    <SelectValue placeholder="请选择状态" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="1">启用</SelectItem>
                    <SelectItem value="0">禁用</SelectItem>
                  </SelectContent>
                </Select>
    #elseif(column.property.endsWith("Type") || column.property.endsWith("Status"))
                <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                  <SelectTrigger>
                    <SelectValue placeholder="请选择#(processColumnComment(column.comment))" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="0">选项1</SelectItem>
                    <SelectItem value="1">选项2</SelectItem>
                  </SelectContent>
                </Select>
    #elseif(column.property.contains("remark") || column.property.contains("description"))
                <Textarea 
                  placeholder="请输入#(processColumnComment(column.comment))"
                  {...field}
                />
    #elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")
                <Input 
                  type="number"
                  placeholder="请输入#(processColumnComment(column.comment))"
                  {...field}
                  onChange={(e) => field.onChange(Number(e.target.value))}
                />
    #else
                <Input 
                  placeholder="请输入#(processColumnComment(column.comment))"
                  {...field}
                />
    #end
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
  #end
#end

        <div className="flex justify-end space-x-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {initialData ? '更新' : '创建'}
          </Button>
        </div>
      </form>
    </Form>
  )
}