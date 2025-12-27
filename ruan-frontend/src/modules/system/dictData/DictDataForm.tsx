'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, TextareaField } from '@/modules/commons/components/FormField'
import type { SysDictData, DictDataCreateDto, DictDataUpdateDto } from './dictData.types'

// 表单验证Schema
const dictDataSchema = z.object({
  dictCode: z.string().max(100, '字典标识长度不能超过100个字符').min(1, '字典标识不能为空'),
  dictLabel: z.string().max(100, '字典标签长度不能超过100个字符').min(1, '字典标签不能为空'),
  dictValue: z.string().max(100, '字典键值长度不能超过100个字符').min(1, '字典键值不能为空'),
  parentId: z.number().optional(),
  sortOrder: z.number().min(1, '显示顺序不能为空'),
  tagColor: z.string().max(100, '标签颜色长度不能超过100个字符').optional(),
  remark: z.string().max(500, '备注长度不能超过500个字符').optional(),
})

type DictDataFormData = z.infer<typeof dictDataSchema>

interface DictDataFormProps {
  initialData?: SysDictData
  defaultParentId?: number
  defaultDictCode?: string | null
  onSubmit: (data: DictDataCreateDto | DictDataUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function DictDataForm({ 
  initialData, 
  defaultParentId,
  defaultDictCode,
  onSubmit, 
  onCancel, 
  loading = false 
}: DictDataFormProps) {
  const form = useForm<DictDataFormData>({
    resolver: zodResolver(dictDataSchema),
    defaultValues: {
      dictCode: initialData?.dictCode || defaultDictCode || '',
      dictLabel: initialData?.dictLabel || '',
      dictValue: initialData?.dictValue || '',
      parentId: initialData?.parentId || defaultParentId || 0,
      sortOrder: initialData?.sortOrder || 0,
      tagColor: initialData?.tagColor || '',
      remark: initialData?.remark || '',
    },
  })

  const handleSubmit = (data: DictDataFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as DictDataUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as DictDataCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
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
          name="dictLabel"
          label="字典标签"
          required
          placeholder="请输入字典标签"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="dictValue"
          label="字典键值"
          required
          placeholder="请输入字典键值"
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="parentId"
          label="父级字典ID"
          placeholder="请输入父级字典ID"
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="sortOrder"
          label="显示顺序"
          required
          placeholder="请输入显示顺序"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="tagColor"
          label="标签颜色"
          placeholder="请输入标签颜色"
          disabled={loading}
        />
        
        <TextareaField
          control={form.control}
          name="remark"
          label="备注"
          placeholder="请输入备注"
          rows={3}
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