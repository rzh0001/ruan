'use client'

import { useMemo } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useQuery } from '@tanstack/react-query'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, TextareaField, SelectField } from '@/components/form'
import { projectApi } from '@/modules/pm/project/project.data'
import { taskApi } from '@/modules/pm/task/task.data'
import { pmCodeOptions } from '@/modules/pm/pm.shared'
import type { PmBadCaseCreateDto, PmBadCaseUpdateDto, PmBadCaseVO } from './badCase.data'

const badCaseSchema = z.object({
  projectId: z.string().min(1, '所属项目不能为空'),
  taskId: z.string().min(1, '关联任务不能为空'),
  content: z.string().min(1, '错误现象不能为空').max(5000, '错误现象长度不能超过 5000'),
  lesson: z.string().max(5000, '正确做法长度不能超过 5000').optional(),
  source: z.string().min(1, '来源端不能为空'),
  category: z.string().optional(),
  status: z.string().optional(),
  actorType: z.string().optional(),
  activityId: z.string().optional(),
  standardId: z.string().optional(),
})

type BadCaseFormData = z.infer<typeof badCaseSchema>

interface BadCaseFormProps {
  initialData?: PmBadCaseVO | null
  defaultProjectId?: string
  onSubmit: (data: PmBadCaseCreateDto | PmBadCaseUpdateDto) => Promise<void> | void
  onCancel: () => void
  loading?: boolean
}

const optionalText = (value?: string) => value?.trim() || undefined

export function BadCaseForm({
  initialData,
  defaultProjectId,
  onSubmit,
  onCancel,
  loading,
}: BadCaseFormProps) {
  const isEdit = Boolean(initialData)

  const form = useForm<BadCaseFormData>({
    resolver: zodResolver(badCaseSchema),
    defaultValues: {
      projectId: initialData?.projectId ?? defaultProjectId ?? '',
      taskId: initialData?.taskId ?? '',
      content: initialData?.content ?? '',
      lesson: initialData?.lesson ?? '',
      source: initialData?.source ?? 'frontend',
      category: initialData?.category ?? '',
      status: initialData?.status ?? 'open',
      actorType: initialData?.actorType ?? '',
      activityId: initialData?.activityId ?? '',
      standardId: initialData?.standardId ?? '',
    },
  })

  const selectedProjectId = useWatch({ control: form.control, name: 'projectId' }) || ''

  const projectOptions = useQuery({
    queryKey: ['pm', 'project', 'options'],
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
  })
  const taskOptions = useQuery({
    queryKey: ['pm', 'task', 'options', selectedProjectId],
    queryFn: () => taskApi.page({ projectId: selectedProjectId, pageNum: 1, pageSize: 100 }),
    enabled: Boolean(selectedProjectId) && !isEdit,
  })

  const projects = useMemo(
    () => projectOptions.data?.data?.records ?? [],
    [projectOptions.data],
  )
  const tasks = useMemo(() => taskOptions.data?.data?.records ?? [], [taskOptions.data])

  const handleSubmit = (values: BadCaseFormData) => {
    if (isEdit && initialData) {
      const updateData: PmBadCaseUpdateDto = {
        version: initialData.version,
        content: values.content.trim(),
        lesson: optionalText(values.lesson),
        source: values.source,
        category: optionalText(values.category),
        status: optionalText(values.status),
      }
      void onSubmit(updateData)
      return
    }

    const createData: PmBadCaseCreateDto = {
      projectId: values.projectId,
      taskId: values.taskId,
      content: values.content.trim(),
      lesson: optionalText(values.lesson),
      source: values.source,
      category: optionalText(values.category),
      status: optionalText(values.status),
      actorType: optionalText(values.actorType),
      activityId: optionalText(values.activityId),
      standardId: optionalText(values.standardId),
    }
    void onSubmit(createData)
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        {!isEdit && (
          <>
            <SelectField
              control={form.control}
              name="projectId"
              label="所属项目"
              required
              options={projects.map((p) => ({ label: `${p.key} · ${p.name}`, value: p.id }))}
              placeholder="请选择所属项目"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="taskId"
              label="关联任务"
              required
              options={tasks.map((t) => ({ label: `${t.key} ${t.title}`, value: t.id }))}
              placeholder={selectedProjectId ? '请选择关联任务' : '请先选择所属项目'}
              disabled={loading || !selectedProjectId}
            />
          </>
        )}

        <TextareaField
          control={form.control}
          name="content"
          label="错误现象"
          required
          rows={4}
          placeholder="描述哪里犯错了、具体现象与影响"
          disabled={loading}
        />
        <TextareaField
          control={form.control}
          name="lesson"
          label="正确做法"
          rows={3}
          placeholder="沉淀结论、应检查项或规避方式"
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="source"
          label="来源端"
          required
          options={pmCodeOptions('badcaseSource')}
          allowClear={false}
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="category"
          label="分类"
          options={pmCodeOptions('badcaseCategory')}
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="status"
          label="处理状态"
          options={pmCodeOptions('badcaseStatus')}
          disabled={loading}
        />
        {!isEdit && (
          <>
            <SelectField
              control={form.control}
              name="actorType"
              label="记录者"
              options={pmCodeOptions('actorType')}
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="activityId"
              label="关联活动"
              placeholder="可选，UUID 字符串"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="standardId"
              label="验收标准"
              placeholder="可选，UUID 字符串"
              disabled={loading}
            />
          </>
        )}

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
