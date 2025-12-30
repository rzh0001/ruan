'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, TextareaField, DictSelectField } from '@/modules/commons/components/FormField'
import type { SysConfig, ConfigCreateDto, ConfigUpdateDto } from './config.types'

// 表单验证Schema
const configSchema = z.object({
  module: z.string().max(50, '模块长度不能超过50个字符').min(1, '模块不能为空'),
  code: z.string().max(50, '键长度不能超过50个字符').min(1, '键不能为空'),
  value: z.string().max(200, '值长度不能超过200个字符').optional(),
  remark: z.string().max(200, '描述长度不能超过200个字符').optional(),
})

type ConfigFormData = z.infer<typeof configSchema>

interface ConfigFormProps {
  initialData?: SysConfig
  onSubmit: (data: ConfigCreateDto | ConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function ConfigForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false 
}: ConfigFormProps) {
  const form = useForm<ConfigFormData>({
    resolver: zodResolver(configSchema),
    defaultValues: {
      module: initialData?.module || '',
      code: initialData?.code || '',
      value: initialData?.value || '',
      remark: initialData?.remark || '',
    },
  })

  const handleSubmit = (data: ConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as ConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as ConfigCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <DictSelectField
            control={form.control}
            name="module"
            label="模块"
            required
            placeholder="请选择模块"
            dictCode='system_module'
            disabled={loading}
          />
          <TextField
            control={form.control}
            name="code"
            label="键"
            required
            placeholder="请输入键"
            disabled={loading}
          />
        </div>
        
        <TextField
          control={form.control}
          name="value"
          label="值"
          placeholder="请输入值"
          disabled={loading}
        />
        
        <TextareaField
          control={form.control}
          name="remark"
          label="描述"
          placeholder="请输入描述"
          rows={3}
          disabled={loading}
        />

        <div className="flex justify-end gap-3 pt-6 border-t border-gray-200">
          <Button type="button" variant="outline" onClick={onCancel} size="lg">
            取消
          </Button>
          <Button type="submit" disabled={loading} size="lg">
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}