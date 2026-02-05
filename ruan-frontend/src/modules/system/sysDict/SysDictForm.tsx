'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, TextareaField, PhoneField, DictClearField, IconField, ImageUploadField, CheckboxField } from '@/components/form'
import type { SysDict, SysDictCreateDto, SysDictUpdateDto } from './sysDict.types'

// 表单验证模式
const sysDictSchema = z.object({
  dictName: z.string().max(100, '长度不能超过100个字符').min(1, '字典名称不能为空'),
  dictCode: z.string().max(40, '长度不能超过40个字符').min(1, '字典标识不能为空'),
  description: z.string().max(500, '长度不能超过500个字符').optional(),
})

type SysDictFormData = z.infer<typeof sysDictSchema>

interface SysDictFormProps {
  initialData?: Partial<SysDict>
  onSubmit: (data: SysDictCreateDto | SysDictUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysDictForm({ initialData, onSubmit, onCancel, loading }: SysDictFormProps) {
  const form = useForm<SysDictFormData>({
    resolver: zodResolver(sysDictSchema),
    defaultValues: {
      dictName: initialData?.dictName ?? '',
      dictCode: initialData?.dictCode ?? '',
      description: initialData?.description ?? '',
    },
  })

  const handleSubmit = (data: SysDictFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysDictUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysDictCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="dictName"
              label="字典名称"
              required
              placeholder="请输入字典名称"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictCode"
              label="字典标识"
              required
              placeholder="请输入字典标识"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="description"
              label="字典描述"
              placeholder="请输入字典描述"
              disabled={loading}
            />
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