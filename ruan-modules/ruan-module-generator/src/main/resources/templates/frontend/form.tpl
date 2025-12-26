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
  defaultParentId?: number
  onSubmit: (data: #(frontendComponentName)CreateDto | #(frontendComponentName)UpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function #(frontendComponentName)Form({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false 
}: #(frontendComponentName)FormProps) {
  const form = useForm<#(frontendComponentName)FormData>({
    resolver: zodResolver(#(frontendEntityName)Schema),
    defaultValues: {
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
    #if(column.property == "parentId")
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
        <FormField
          control={form.control}
          name="#(column.property)"
          render={({ field }) => (
    #if(column.property.contains("remark") || column.property.contains("description"))
            <FormItem className="grid grid-cols-4 items-start gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium pt-2">
                #(processColumnComment(column.comment))#if(column.nullable == 0)
                <span className="text-red-500 text-xs ml-1">●</span>#end
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Textarea 
                    placeholder="请输入#(processColumnComment(column.comment))"
                    {...field}
                    disabled={loading}
                    rows={3}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
    #else
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                #(processColumnComment(column.comment))#if(column.nullable == 0)
                <span className="text-red-500 text-xs">●</span>#end
              </FormLabel>
              <div className="col-span-3">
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
      #elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")
                  <Input 
                    type="number"
                    placeholder="请输入#(processColumnComment(column.comment))"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value))}
                    disabled={loading}
                  />
      #elseif(column.propertySimpleType == "LocalDateTime")
                  <Input 
                    type="datetime-local"
                    placeholder="请选择#(processColumnComment(column.comment))"
                    {...field}
                    disabled={loading}
                  />
      #else
                  <Input 
                    placeholder="请输入#(processColumnComment(column.comment))"
                    {...field}
                    disabled={loading}
                  />
      #end
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
    #end
          )}
        />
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