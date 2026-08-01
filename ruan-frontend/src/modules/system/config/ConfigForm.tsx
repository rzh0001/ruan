'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, TextareaField } from '@/components/form'
import type { SysConfig, ConfigCreateDto, ConfigUpdateDto } from './config.types'

// 表单验证Schema
const configSchema = z.object({
  configName: z.string().max(50, '参数名称长度不能超过50个字符').min(1, '参数名称不能为空'),
  configKey: z.string().max(50, '参数键名长度不能超过50个字符').min(1, '参数键名不能为空'),
  configValue: z.string().max(500, '参数键值长度不能超过500个字符').min(1, '参数键值不能为空'),
  remark: z.string().max(200, '备注长度不能超过200个字符').optional(),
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
  loading = false,
}: ConfigFormProps) {
  const form = useForm<ConfigFormData>({
    resolver: zodResolver(configSchema),
    defaultValues: {
      configName: initialData?.configName || '',
      configKey: initialData?.configKey || '',
      configValue: initialData?.configValue || '',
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
        <TextField
          control={form.control}
          name="configName"
          label="参数名称"
          required
          placeholder="请输入参数名称"
          disabled={loading}
        />

        <TextField
          control={form.control}
          name="configKey"
          label="参数键名"
          required
          placeholder="请输入参数键名，如 sys.account.initPassword"
          disabled={loading}
        />

        <TextareaField
          control={form.control}
          name="configValue"
          label="参数键值"
          required
          placeholder="请输入参数键值"
          rows={3}
          disabled={loading}
        />

        <TextareaField
          control={form.control}
          name="remark"
          label="备注"
          placeholder="请输入备注"
          rows={2}
          disabled={loading}
        />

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
