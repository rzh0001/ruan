'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Switch } from '@/components/ui/switch'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
#if(dictFields && dictFields.size() > 0)
import { DictSelect } from '@/modules/commons/components/DictSelect'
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
    <Card>
      <CardHeader>
        <CardTitle>{initialData ? '编辑' : '新增'}#(tableComment)</CardTitle>
      </CardHeader>
      <CardContent>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4">
#for(field : formFields)
#if(!field.isPrimaryKey)
          <div className="space-y-2">
            <Label htmlFor="#(field.javaFieldName)">#(field.fieldLabel)#if(field.isRequired == 1) *#end</Label>
#if(field.formType == "textarea")
            <Textarea
              id="#(field.javaFieldName)"
              {...form.register('#(field.javaFieldName)')}
              placeholder="#(field.placeholder)"
              disabled={loading}
            />
#elseif(field.formType == "switch")
            <Switch
              checked={form.watch('#(field.javaFieldName)')}
              onCheckedChange={(checked) => form.setValue('#(field.javaFieldName)', checked)}
              disabled={loading}
            />
#elseif(field.formType == "select" && field.dictCode)
            <DictSelect
              dictCode="#(field.dictCode)"
              value={form.watch('#(field.javaFieldName)')}
              onChange={(value) => form.setValue('#(field.javaFieldName)', value)}
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "number")
            <Input
              id="#(field.javaFieldName)"
              type="number"
              {...form.register('#(field.javaFieldName)', { valueAsNumber: true })}
              placeholder="#(field.placeholder)"
              disabled={loading}
            />
#else
            <Input
              id="#(field.javaFieldName)"
              type="#(field.formType)"
              {...form.register('#(field.javaFieldName)')}
              placeholder="#(field.placeholder)"
              disabled={loading}
            />
#end
            {form.formState.errors.#(field.javaFieldName) && (
              <p className="text-sm text-red-600">
                {form.formState.errors.#(field.javaFieldName)?.message}
              </p>
            )}
          </div>
#end
#end

          <div className="flex justify-end space-x-2 pt-4">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading}>
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading}>
              {loading ? '保存中...' : '保存'}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}