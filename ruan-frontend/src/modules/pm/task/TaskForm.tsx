'use client'

import { useEffect, useMemo, useRef } from 'react'
import { useForm, useFieldArray, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useQuery } from '@tanstack/react-query'
import { Button } from '@/components/ui/button'
import { Form, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'
import { TextField, TextareaField, SelectField, NumberField } from '@/components/form'
import { projectApi, useProjectMembers } from '@/modules/pm/project/project.data'
import { pmCodeOptions } from '@/modules/pm/pm.shared'
import { ParentTaskPicker } from './ParentTaskPicker'
import type { PmTaskCreateDto, PmTaskUpdateDto, PmTaskVO } from './task.data'

const taskSchema = z.object({
  projectId: z.string().min(1, '所属项目不能为空'),
  title: z.string().min(1, '任务标题不能为空').max(500, '任务标题长度不能超过 500'),
  type: z.string().min(1, '任务类型不能为空'),
  description: z.string().max(50000, '任务描述不能超过 50000').optional(),
  status: z.string().optional(),
  priority: z.number().min(1).max(5).optional(),
  assigneeId: z.string().optional(),
  parentId: z.string().optional(),
  planId: z.string().optional(),
  estimate: z.number().min(0, '估点不能为负数').optional(),
  standards: z.array(
    z.object({
      content: z.string().min(1, '验收标准内容不能为空').max(1000, '验收标准不能超过 1000'),
      caseLines: z.string().optional(),
    }),
  ),
})

type TaskFormData = z.infer<typeof taskSchema>

interface TaskFormProps {
  initialData?: PmTaskVO | null
  defaultProjectId?: string
  defaultParentId?: string
  /** 新建时默认任务类型（如从任务详情拆解子任务默认 subtask） */
  defaultType?: string
  onSubmit: (data: PmTaskCreateDto | PmTaskUpdateDto) => Promise<void> | void
  onCancel: () => void
  loading?: boolean
}

const optionalText = (value?: string) => value?.trim() || undefined

export function TaskForm({
  initialData,
  defaultProjectId,
  defaultParentId,
  defaultType,
  onSubmit,
  onCancel,
  loading,
}: TaskFormProps) {
  const isEdit = Boolean(initialData)

  const form = useForm<TaskFormData>({
    resolver: zodResolver(taskSchema),
    defaultValues: {
      projectId: initialData?.projectId ?? defaultProjectId ?? '',
      title: initialData?.title ?? '',
      type: initialData?.type ?? defaultType ?? 'task',
      description: initialData?.description ?? '',
      status: initialData?.status ?? '',
      priority: initialData?.priority ?? 3,
      assigneeId: initialData?.assigneeId ?? '',
      parentId: initialData?.parentId ?? defaultParentId ?? '',
      planId: initialData?.planId ?? '',
      estimate: initialData?.estimate ?? undefined,
      standards: [],
    },
  })

  const { fields, append, remove } = useFieldArray({ control: form.control, name: 'standards' })
  const projectId = useWatch({ control: form.control, name: 'projectId' }) || ''
  const type = useWatch({ control: form.control, name: 'type' }) || ''
  const parentId = useWatch({ control: form.control, name: 'parentId' }) || ''

  // 归属项目或任务类型变化后，原父任务可能不属于新项目或类型不匹配，清空已选父任务
  const prevProjectIdRef = useRef(projectId)
  const prevTypeRef = useRef(type)
  useEffect(() => {
    if (prevProjectIdRef.current !== projectId) {
      prevProjectIdRef.current = projectId
      form.setValue('parentId', '')
    }
  }, [projectId, form])
  useEffect(() => {
    if (prevTypeRef.current !== type) {
      prevTypeRef.current = type
      form.setValue('parentId', '')
    }
  }, [type, form])

  const projectQuery = useQuery({
    queryKey: ['pm', 'project', 'options'],
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
  })
  const statusQuery = useQuery({
    queryKey: ['pm', 'project', 'statuses', projectId],
    queryFn: () => projectApi.listStatuses(projectId),
    enabled: Boolean(projectId),
  })
  const planQuery = useQuery({
    queryKey: ['pm', 'project', 'plans', projectId],
    queryFn: () => projectApi.listPlans(projectId),
    enabled: Boolean(projectId),
  })
  const membersQuery = useProjectMembers(projectId)

  const projects = useMemo(() => projectQuery.data?.data?.records ?? [], [projectQuery.data])
  const statuses = useMemo(
    () => [...(statusQuery.data?.data ?? [])].sort((a, b) => a.sortOrder - b.sortOrder),
    [statusQuery.data],
  )
  const plans = useMemo(() => planQuery.data?.data ?? [], [planQuery.data])
  const assigneeOptions = useMemo(() => {
    const members = membersQuery.data?.data ?? []
    const options = members.map((member) => ({
      label: member.accountName || '未知成员',
      value: member.accountId,
    }))
    if (
      initialData?.assigneeId &&
      !options.some((option) => option.value === initialData.assigneeId)
    ) {
      options.unshift({
        label: initialData.assigneeName || '未知成员',
        value: initialData.assigneeId,
      })
    }
    return options
  }, [membersQuery.data, initialData])

  const handleSubmit = (values: TaskFormData) => {
    const base = {
      title: values.title.trim(),
      type: values.type,
      description: optionalText(values.description),
      priority: values.priority,
      assigneeId: optionalText(values.assigneeId),
      parentId: optionalText(values.parentId),
      planId: optionalText(values.planId),
      estimate: values.estimate,
    }

    if (isEdit && initialData) {
      const updateData: PmTaskUpdateDto = {
        ...base,
        version: initialData.version,
        status: optionalText(values.status),
      }
      void onSubmit(updateData)
      return
    }

    const createData: PmTaskCreateDto = {
      ...base,
      projectId: values.projectId,
      status: optionalText(values.status),
      standards: values.standards.length
        ? values.standards.map((item) => ({
            content: item.content.trim(),
            cases: item.caseLines
              ?.split('\n')
              .map((line) => line.trim())
              .filter(Boolean)
              .map((content) => ({ content })),
          }))
        : undefined,
    }
    void onSubmit(createData)
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        {!isEdit && (
          <SelectField
            control={form.control}
            name="projectId"
            label="所属项目"
            required
            options={projects.map((p) => ({ label: `${p.key} · ${p.name}`, value: p.id }))}
            placeholder="请选择所属项目"
            disabled={loading}
          />
        )}
        <TextField
          control={form.control}
          name="title"
          label="任务标题"
          required
          placeholder="请输入任务标题"
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="type"
          label="任务类型"
          required
          options={pmCodeOptions('taskType')}
          allowClear={false}
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="status"
          label="任务状态"
          options={statuses.map((s) => ({ label: s.name, value: s.code }))}
          placeholder={statuses.length ? '请选择状态（默认待规划）' : '默认待规划'}
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="priority"
          label="优先级"
          options={pmCodeOptions('priority').map((o) => ({
            label: `${o.value} · ${o.label}`,
            value: Number(o.value),
          }))}
          allowClear={false}
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="estimate"
          label="估点/工时"
          placeholder="可选"
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="planId"
          label="所属计划"
          options={plans.map((p) => ({ label: p.name, value: p.id }))}
          disabled={loading}
        />
        <SelectField
          control={form.control}
          name="assigneeId"
          label="执行人"
          options={assigneeOptions}
          placeholder={membersQuery.isLoading ? '加载成员...' : '未指派'}
          disabled={loading}
        />
        <FormField
          control={form.control}
          name="parentId"
          render={() => (
            <FormItem className="flex items-start gap-4">
              <FormLabel className="w-24 shrink-0 pt-2 text-center text-sm font-medium">
                父任务
              </FormLabel>
              <div className="flex flex-1 flex-col gap-1.5">
                <ParentTaskPicker
                  projectId={projectId}
                  value={parentId}
                  childType={type}
                  excludeTaskId={initialData?.id}
                  onChange={(nextParentId) =>
                    form.setValue('parentId', nextParentId, { shouldValidate: true })
                  }
                  disabled={loading}
                />
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <TextareaField
          control={form.control}
          name="description"
          label="任务描述"
          rows={4}
          placeholder="支持 Markdown / 结构化描述"
          disabled={loading}
        />

        {!isEdit && (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-sm font-medium">初始验收标准（可选）</span>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => append({ content: '', caseLines: '' })}
              >
                添加标准
              </Button>
            </div>
            {fields.map((field, index) => (
              <div
                key={field.id}
                className="space-y-2 rounded-(--radius-ui-btn) border p-3"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs text-muted-foreground">标准 {index + 1}</span>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    onClick={() => remove(index)}
                  >
                    移除
                  </Button>
                </div>
                <TextField
                  control={form.control}
                  name={`standards.${index}.content`}
                  label="验收条件"
                  required
                  disabled={loading}
                />
                <TextareaField
                  control={form.control}
                  name={`standards.${index}.caseLines`}
                  label="测试案例"
                  rows={2}
                  description="每行一条测试案例"
                  disabled={loading}
                />
              </div>
            ))}
          </div>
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
