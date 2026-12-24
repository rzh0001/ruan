'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, TextareaField } from '@/components/form'
import type { PmProjectCreateDto, PmProjectUpdateDto, PmProjectVO } from './project.data'

const projectSchema = z.object({
  key: z
    .string()
    .min(1, '项目KEY不能为空')
    .max(16, '项目KEY长度不能超过 16')
    .regex(/^[A-Za-z0-9]+$/, '项目KEY只能包含字母与数字'),
  name: z.string().min(1, '项目名称不能为空').max(200, '项目名称长度不能超过 200'),
  description: z.string().max(5000, '项目描述长度不能超过 5000').optional(),
  repoUrl: z.string().max(500, '仓库地址长度不能超过 500').optional(),
  baseBranch: z.string().max(100, '基线分支长度不能超过 100').optional(),
})

type ProjectFormData = z.infer<typeof projectSchema>

interface ProjectFormProps {
  initialData?: PmProjectVO | null
  onSubmit: (data: PmProjectCreateDto | PmProjectUpdateDto) => Promise<void> | void
  onCancel: () => void
  loading?: boolean
}

const optionalText = (value?: string) => value?.trim() || undefined

export function ProjectForm({ initialData, onSubmit, onCancel, loading }: ProjectFormProps) {
  const isEdit = Boolean(initialData)
  const form = useForm<ProjectFormData>({
    resolver: zodResolver(projectSchema),
    defaultValues: {
      key: initialData?.key ?? '',
      name: initialData?.name ?? '',
      description: initialData?.description ?? '',
      repoUrl: initialData?.repoUrl ?? '',
      baseBranch: initialData?.baseBranch ?? '',
    },
  })

  const handleSubmit = (values: ProjectFormData) => {
    const base: PmProjectCreateDto = {
      key: values.key.trim(),
      name: values.name.trim(),
      description: optionalText(values.description),
      repoUrl: optionalText(values.repoUrl),
      baseBranch: optionalText(values.baseBranch),
    }
    if (isEdit && initialData) {
      void onSubmit({ ...base, version: initialData.version })
      return
    }
    void onSubmit(base)
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <TextField
          control={form.control}
          name="key"
          label="项目 KEY"
          required
          placeholder="如 PROJ（工作项编号前缀，1-16 位字母数字）"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="name"
          label="项目名称"
          required
          placeholder="请输入项目名称"
          disabled={loading}
        />
        <TextareaField
          control={form.control}
          name="description"
          label="项目描述"
          rows={3}
          placeholder="可选"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="repoUrl"
          label="仓库地址"
          placeholder="可选，代码仓库地址指针"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="baseBranch"
          label="基线分支"
          placeholder="可选，如 master"
          disabled={loading}
        />
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : isEdit ? '更新' : '创建'}
          </Button>
        </div>
      </form>
    </Form>
  )
}
