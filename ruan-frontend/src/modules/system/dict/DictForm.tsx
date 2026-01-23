'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, TextareaField } from '@/components/form'
import type { SysDict, DictCreateDto, DictUpdateDto } from './dict.types'

// 表单验证Schema
const dictSchema = z.object({
  dictName: z.string().max(100, '字典名称长度不能超过100个字符').min(1, '字典名称不能为空'),
  dictCode: z.string().max(40, '字典标识长度不能超过40个字符').min(1, '字典标识不能为空'),
  description: z.string().max(500, '字典描述长度不能超过500个字符').optional(),
})

type DictFormData = z.infer<typeof dictSchema>

interface DictFormProps {
  initialData?: SysDict | Partial<SysDict>
  defaultParentId?: number
  onSubmit: (data: DictCreateDto | DictUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function DictForm({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false 
}: DictFormProps) {
  const form = useForm<DictFormData>({
    resolver: zodResolver(dictSchema),
    defaultValues: {
      dictName: initialData?.dictName || '',
      dictCode: initialData?.dictCode || '',
      description: initialData?.description || '',
    },
  })

  const handleSubmit = (data: DictFormData) => {
    if (initialData && 'id' in initialData && initialData.id) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as DictUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as DictCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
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
        
        <TextareaField
          control={form.control}
          name="description"
          label="字典描述"
          placeholder="请输入字典描述"
          rows={3}
          disabled={loading}
        />

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : (initialData && 'id' in initialData && initialData.id ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}