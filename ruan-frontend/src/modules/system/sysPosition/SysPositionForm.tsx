'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, TextareaField, PhoneField, DictClearField, IconField, ImageUploadField, CheckboxField } from '@/components/form'
import type { SysPosition, SysPositionCreateDto, SysPositionUpdateDto } from './sysPosition.types'

// 表单验证模式
const sysPositionSchema = z.object({
  positionName: z.string().max(50, '长度不能超过50个字符').min(1, '职位名称不能为空'),
  positionCode: z.string().max(50, '长度不能超过50个字符').optional(),
  positionLevel: z.number().int('请输入整数').optional(),
  description: z.string().max(200, '长度不能超过200个字符').optional(),
  status: z.number().int('请输入整数').optional(),
})

type SysPositionFormData = z.infer<typeof sysPositionSchema>

interface SysPositionFormProps {
  initialData?: SysPosition
  onSubmit: (data: SysPositionCreateDto | SysPositionUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysPositionForm({ initialData, onSubmit, onCancel, loading }: SysPositionFormProps) {
  const form = useForm<SysPositionFormData>({
    resolver: zodResolver(sysPositionSchema),
    defaultValues: {
      positionName: initialData?.positionName ?? '',
      positionCode: initialData?.positionCode ?? '',
      positionLevel: initialData?.positionLevel ?? 1,
      description: initialData?.description ?? '',
      status: initialData?.status ?? 1,
    },
  })

  const handleSubmit = (data: SysPositionFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysPositionUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysPositionCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="positionName"
              label="职位名称"
              required
              placeholder="请输入职位名称"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="positionCode"
              label="职位编码"
              placeholder="请输入职位编码"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="positionLevel"
              label="职位级别"
              placeholder="请输入职位级别"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="description"
              label="职位描述"
              placeholder="请输入职位描述"
              disabled={loading}
            />
            <DictClearField
              control={form.control}
              name="status"
              label="状态"
              dictCode="ENABLE_STATUS"
              placeholder="请选择状态"
              disabled={loading}
              valueType="number"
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