'use client'

import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Plus, RefreshCw } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { useCrudPage } from '@/hooks/useCrudPage'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmStatusGlyph } from '@/modules/pm/PmStatusGlyph'
import { PmViewHead } from '@/modules/pm/PmViewHead'
import {
  pmCodeLabel,
  pmCodeOptions,
  pmPriorityGlyph,
  pmTimeCompact,
} from '@/modules/pm/pm.shared'
import { useProjectStatuses, type PmTaskStateVO } from './project.data'
import { TaskDetailDialog } from '@/modules/pm/task/TaskDetailDialog'
import { TaskForm } from '@/modules/pm/task/TaskForm'
import {
  taskApi,
  useChangeTaskStatus,
  useCreateTask,
  useDeleteTask,
  useUpdateTask,
  type PmTaskCreateDto,
  type PmTaskUpdateDto,
  type PmTaskVO,
} from '@/modules/pm/task/task.data'

const selectClass =
  'h-6 rounded-(--radius-ui-input) border border-border bg-background px-2 text-[11.5px] text-foreground'

function TaskRow({
  task,
  states,
  changing,
  onOpen,
  onEdit,
  onDelete,
  onChangeStatus,
}: {
  task: PmTaskVO
  states: PmTaskStateVO[]
  changing: boolean
  onOpen: () => void
  onEdit: () => void
  onDelete: () => void
  onChangeStatus: (status: string) => void
}) {
  const assigneeLabel = task.assigneeName || (task.assigneeId ? task.assigneeId.slice(0, 8) : '未指派')
  return (
    <div
      role="button"
      tabIndex={0}
      onClick={onOpen}
      onKeyDown={(event) => {
        // 仅行本身聚焦时的 Enter 打开详情，避免内层状态按钮/编辑按钮按 Enter 冒泡触发
        if (event.key === 'Enter' && event.target === event.currentTarget) onOpen()
      }}
      className="group flex min-h-[33px] cursor-pointer items-center gap-2 border-b border-border px-5 py-1.5 transition-colors hover:bg-muted/40"
    >
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <button
            type="button"
            aria-label={`修改 ${task.key} 状态`}
            disabled={changing}
            className="rounded-full p-0.5 transition-opacity hover:bg-muted disabled:opacity-50"
            onClick={(event) => event.stopPropagation()}
          >
            <PmStatusGlyph color={task.statusColor} category={task.statusCategory} />
          </button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="start" className="w-44" onClick={(event) => event.stopPropagation()}>
          <DropdownMenuLabel>修改状态</DropdownMenuLabel>
          {states.map((state) => (
            <DropdownMenuItem
              key={state.id}
              disabled={state.code === task.status}
              onClick={() => onChangeStatus(state.code)}
            >
              <PmStatusGlyph color={state.color} category={state.category} size={11} />
              <span className="flex-1 truncate">{state.name}</span>
            </DropdownMenuItem>
          ))}
        </DropdownMenuContent>
      </DropdownMenu>

      <span className="whitespace-nowrap font-mono text-[11px] text-muted-foreground">{task.key}</span>
      <span className="min-w-0 flex-1 truncate text-xs text-foreground">{task.title}</span>
      <span className="whitespace-nowrap rounded border border-border px-1.5 py-px text-[10px] text-muted-foreground">
        {pmCodeLabel('taskType', task.type)}
      </span>
      <span
        className="w-9 whitespace-nowrap text-center text-[11px] text-muted-foreground"
        title={`优先级：${pmCodeLabel('priority', task.priority)}`}
      >
        {pmPriorityGlyph(task.priority)}
      </span>
      <span className="w-9 whitespace-nowrap text-right text-[10.5px] tabular-nums text-muted-foreground">
        {task.standardsTotal !== undefined && task.standardsTotal !== null
          ? `${task.standardsPassed ?? 0}/${task.standardsTotal}`
          : '—'}
      </span>
      <span className="flex w-16 items-center justify-end gap-1" title={assigneeLabel}>
        <PmAvatar name={assigneeLabel} seed={task.assigneeId ?? assigneeLabel} size={18} />
      </span>
      <span className="w-[66px] whitespace-nowrap text-right text-[10.5px] text-muted-foreground">
        {pmTimeCompact(task.updated ?? task.created)}
      </span>
      <span className="flex shrink-0 items-center gap-1 opacity-0 transition-opacity group-hover:opacity-100">
        <button
          type="button"
          className="text-[10.5px] text-primary hover:underline"
          onClick={(event) => {
            event.stopPropagation()
            onEdit()
          }}
        >
          编辑
        </button>
        <button
          type="button"
          className="text-[10.5px] text-destructive hover:underline"
          onClick={(event) => {
            event.stopPropagation()
            onDelete()
          }}
        >
          删除
        </button>
      </span>
    </div>
  )
}

/** 项目工作区 · 任务列表：按项目生效状态字典分组，行内可改状态（带乐观锁 version） */
export function ProjectTasksView({ projectId }: { projectId: string }) {
  const statusQuery = useProjectStatuses(projectId)
  const states = useMemo(() => statusQuery.data?.data ?? [], [statusQuery.data])

  const tasksQuery = useQuery({
    queryKey: ['pmTask', 'project-list', projectId],
    queryFn: () => taskApi.page({ projectId, pageNum: 1, pageSize: 100 }),
  })
  const tasks = useMemo(() => tasksQuery.data?.data?.records ?? [], [tasksQuery.data])
  const totalRow = tasksQuery.data?.data?.totalRow ?? 0

  const [assigneeFilter, setAssigneeFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [priorityFilter, setPriorityFilter] = useState('')

  const createMutation = useCreateTask()
  const updateMutation = useUpdateTask()
  const deleteMutation = useDeleteTask()
  const changeStatusMutation = useChangeTaskStatus()

  const versionsRef = useRef<Map<string, number>>(new Map())
  const rememberData = useCallback((items: PmTaskVO[]) => {
    items.forEach((item) => versionsRef.current.set(item.id, item.version))
  }, [])
  useEffect(() => {
    rememberData(tasks)
  }, [tasks, rememberData])

  const [detailTask, setDetailTask] = useState<PmTaskVO | null>(null)

  const {
    isFormOpen,
    setIsFormOpen,
    editingItem,
    deleteDialog,
    openCreateDialog,
    openEditDialog,
    handleFormSubmit,
    handleDelete,
    confirmDelete,
    isSubmitting,
    handleRefresh,
  } = useCrudPage<PmTaskVO, PmTaskCreateDto, PmTaskUpdateDto>(
    {
      create: createMutation,
      update: {
        mutateAsync: async (data: PmTaskUpdateDto): Promise<void> => {
          if (!editingItem) throw new Error('缺少编辑目标')
          await updateMutation.mutateAsync({ ...data, id: editingItem.id })
        },
        isPending: updateMutation.isPending,
      },
      del: {
        mutateAsync: async (id: string): Promise<void> => {
          const version = versionsRef.current.get(id)
          if (version === undefined) throw new Error('记录版本缺失，请刷新后重试')
          await deleteMutation.mutateAsync({ id, version })
          versionsRef.current.delete(id)
        },
        isPending: deleteMutation.isPending,
      },
    },
    { entityName: '任务', queryKey: 'pmTask', beforeCreate: (data) => ({ ...data, projectId }) },
  )

  const assigneeOptions = useMemo(() => {
    const map = new Map<string, string>()
    tasks.forEach((task) => {
      if (task.assigneeId && !map.has(task.assigneeId)) {
        map.set(task.assigneeId, task.assigneeName || task.assigneeId.slice(0, 8))
      }
    })
    return Array.from(map.entries()).map(([value, label]) => ({ value, label }))
  }, [tasks])

  const filteredTasks = useMemo(
    () =>
      tasks.filter((task) => {
        if (assigneeFilter && task.assigneeId !== assigneeFilter) return false
        if (statusFilter && task.status !== statusFilter) return false
        if (priorityFilter && String(task.priority) !== priorityFilter) return false
        return true
      }),
    [tasks, assigneeFilter, statusFilter, priorityFilter],
  )

  const groups = useMemo(() => {
    const knownCodes = new Set(states.map((state) => state.code))
    const result = states
      .map((state) => ({
        state,
        items: filteredTasks.filter((task) => task.status === state.code),
      }))
      .filter((group) => group.items.length > 0)
    const unknownCodes = Array.from(
      new Set(filteredTasks.map((task) => task.status).filter((code) => !knownCodes.has(code))),
    )
    unknownCodes.forEach((code) => {
      result.push({
        state: {
          id: `unknown-${code}`,
          projectId: null,
          code,
          name: code,
          color: null,
          category: 'todo',
          sortOrder: 9999,
          version: 0,
        },
        items: filteredTasks.filter((task) => task.status === code),
      })
    })
    return result
  }, [states, filteredTasks])

  const hasFilter = Boolean(assigneeFilter || statusFilter || priorityFilter)

  return (
    <div className="flex h-full flex-col">
      <PmViewHead
        title="任务列表"
        subtitle={`按状态分组 · ${filteredTasks.length} 条`}
        actions={
          <>
            <Button size="sm" variant="outline" onClick={handleRefresh}>
              <RefreshCw className="h-3.5 w-3.5" />
              刷新
            </Button>
            <Button size="sm" onClick={openCreateDialog}>
              <Plus className="h-3.5 w-3.5" />
              新建任务
            </Button>
          </>
        }
      />

      <div className="flex flex-wrap items-center gap-1.5 px-5 pb-2.5">
        <select
          aria-label="执行人筛选"
          className={selectClass}
          value={assigneeFilter}
          onChange={(event) => setAssigneeFilter(event.target.value)}
        >
          <option value="">执行人：全部</option>
          {assigneeOptions.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
        <select
          aria-label="状态筛选"
          className={selectClass}
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
        >
          <option value="">状态：全部</option>
          {states.map((state) => (
            <option key={state.id} value={state.code}>
              {state.name}
            </option>
          ))}
        </select>
        <select
          aria-label="优先级筛选"
          className={selectClass}
          value={priorityFilter}
          onChange={(event) => setPriorityFilter(event.target.value)}
        >
          <option value="">优先级：全部</option>
          {pmCodeOptions('priority').map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
        <span className="ml-auto text-[10.5px] text-muted-foreground">
          行内可改状态 · 执行人显示昵称
        </span>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto">
        {tasksQuery.isLoading && (
          <p className="px-5 text-sm text-muted-foreground">加载任务中...</p>
        )}
        {tasksQuery.error && (
          <p className="px-5 text-sm text-destructive">
            {tasksQuery.error instanceof Error ? tasksQuery.error.message : '任务加载失败'}
          </p>
        )}
        {!tasksQuery.isLoading && groups.length === 0 && (
          <p className="px-5 text-sm text-muted-foreground">
            {hasFilter ? '当前筛选条件下没有任务' : '暂无任务'}
          </p>
        )}
        {groups.map(({ state, items }) => (
          <section key={state.id}>
            <div className="flex items-center gap-1.5 border-y border-border bg-muted/20 px-5 py-1.5 text-[11.5px] font-semibold text-foreground">
              <PmStatusGlyph color={state.color} category={state.category} />
              <span>{state.name}</span>
              <span className="font-normal text-muted-foreground">{items.length}</span>
            </div>
            {items.map((task) => (
              <TaskRow
                key={task.id}
                task={task}
                states={states}
                changing={changeStatusMutation.isPending}
                onOpen={() => setDetailTask(task)}
                onEdit={() => openEditDialog(task)}
                onDelete={() => handleDelete(task)}
                onChangeStatus={(nextStatus) => {
                  void changeStatusMutation.mutateAsync({
                    id: task.id,
                    data: { status: nextStatus, version: task.version },
                  })
                }}
              />
            ))}
          </section>
        ))}
        {totalRow > tasks.length && (
          <p className="px-5 py-2 text-xs text-muted-foreground">
            共 {totalRow} 条任务，当前仅展示前 {tasks.length} 条
          </p>
        )}
      </div>

      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editingItem ? `编辑任务 ${editingItem.key}` : '创建任务'}</DialogTitle>
            <DialogDescription>填写任务属性与初始验收标准，提交后由后端校验项目权限。</DialogDescription>
          </DialogHeader>
          <TaskForm
            initialData={editingItem}
            defaultProjectId={projectId}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={isSubmitting}
          />
        </DialogContent>
      </Dialog>

      <TaskDetailDialog
        open={Boolean(detailTask)}
        onOpenChange={(open) => !open && setDetailTask(null)}
        record={detailTask}
      />

      <DeleteConfirmDialog<PmTaskVO>
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item) => item?.title || `ID: ${item?.id}`}
      />
    </div>
  )
}
