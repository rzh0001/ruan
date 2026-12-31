'use client'

import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { pmCodeLabel } from '@/modules/pm/pm.shared'
import { taskApi, type PmTaskVO } from './task.data'

/**
 * 各类子任务允许挂载的父任务类型，与后端 PmTaskBizService.ALLOWED_CHILD_TYPES 对齐：
 * epic→story→task→subtask，bug 可挂 story/task；epic 为顶层任务，不可设置父任务。
 */
const ALLOWED_PARENT_TYPES: Record<string, string[]> = {
  epic: [],
  story: ['epic'],
  task: ['story'],
  bug: ['story', 'task'],
  subtask: ['task'],
}

interface ParentTaskPickerProps {
  projectId: string
  value: string
  /** 当前表单选中的任务类型，用于过滤可选的父任务类型 */
  childType?: string
  /** 编辑时排除任务自身，避免把自己的任务选成父任务 */
  excludeTaskId?: string
  onChange: (parentId: string, task?: PmTaskVO) => void
  disabled?: boolean
}

/**
 * 父任务搜索选择器：按任务标题调用任务列表接口搜索当前项目的候选任务，
 * 用户点选后向上回传任务 ID；已有父任务时通过任务详情接口解析标题，不展示 UUID。
 */
export function ParentTaskPicker({
  projectId,
  value,
  childType,
  excludeTaskId,
  onChange,
  disabled = false,
}: ParentTaskPickerProps) {
  const [keyword, setKeyword] = useState('')
  const [debounced, setDebounced] = useState('')
  const [picked, setPicked] = useState<PmTaskVO | null>(null)

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(keyword.trim()), 250)
    return () => clearTimeout(timer)
  }, [keyword])

  const allowedParentTypes =
    childType && childType in ALLOWED_PARENT_TYPES ? ALLOWED_PARENT_TYPES[childType] : undefined
  const singleParentType = allowedParentTypes?.length === 1 ? allowedParentTypes[0] : undefined
  const searchable = allowedParentTypes === undefined || allowedParentTypes.length > 0

  const resolved = useQuery({
    queryKey: ['pm', 'task', 'parent-task', value],
    queryFn: () => taskApi.detail(value),
    enabled: Boolean(value) && !picked,
    staleTime: 60_000,
    retry: false,
  })

  const candidates = useQuery({
    queryKey: ['pm', 'task', 'parent-candidates', projectId, debounced, singleParentType ?? ''],
    queryFn: () =>
      taskApi.page({
        projectId,
        titleKeyword: debounced,
        type: singleParentType,
        pageNum: 1,
        pageSize: singleParentType ? 20 : 50,
      }),
    enabled: Boolean(projectId) && debounced.length > 0 && !value && searchable,
    staleTime: 30_000,
  })

  if (!searchable) {
    return (
      <div className="rounded-(--radius-ui-btn) border border-border px-3 py-2 text-xs text-muted-foreground">
        {pmCodeLabel('taskType', childType)} 为顶层任务，不支持设置父任务
      </div>
    )
  }

  if (value) {
    const selectedTask = picked && picked.id === value ? picked : (resolved.data?.data?.task ?? null)
    const label = selectedTask
      ? `${selectedTask.key} · ${selectedTask.title}`
      : resolved.isError
        ? '无法加载父任务信息'
        : '加载父任务中...'
    return (
      <div className="flex items-center gap-2 rounded-(--radius-ui-btn) border border-border px-3 py-2 text-sm">
        <div className="min-w-0 flex-1">
          <div className="truncate font-medium text-foreground">{label}</div>
          {selectedTask && (
            <div className="truncate text-xs text-muted-foreground">
              {pmCodeLabel('taskType', selectedTask.type)}
            </div>
          )}
        </div>
        <Button
          type="button"
          size="sm"
          variant="ghost"
          disabled={disabled}
          onClick={() => {
            setPicked(null)
            setKeyword('')
            setDebounced('')
            onChange('')
          }}
        >
          更换
        </Button>
      </div>
    )
  }

  const list = (candidates.data?.data?.records ?? []).filter((item) => {
    if (excludeTaskId && item.id === excludeTaskId) return false
    if (allowedParentTypes && allowedParentTypes.length > 0 && !allowedParentTypes.includes(item.type)) {
      return false
    }
    return true
  })
  const showList = debounced.length > 0

  return (
    <div className="space-y-1.5">
      <Input
        aria-label="按标题搜索父任务"
        placeholder="输入任务标题搜索"
        value={keyword}
        onChange={(event) => setKeyword(event.target.value)}
        disabled={disabled}
      />
      {showList && (
        <div
          role="listbox"
          aria-label="父任务候选列表"
          className="max-h-44 overflow-y-auto rounded-(--radius-ui-btn) border border-border"
        >
          {candidates.isLoading ? (
            <div className="flex items-center gap-1.5 px-2.5 py-2 text-xs text-muted-foreground">
              <Loader2 className="size-3 animate-spin" />
              搜索中...
            </div>
          ) : candidates.error ? (
            <div className="px-2.5 py-2 text-xs text-destructive">搜索失败，请稍后重试</div>
          ) : list.length === 0 ? (
            <div className="px-2.5 py-2 text-xs text-muted-foreground">未找到匹配任务</div>
          ) : (
            list.map((candidate) => (
              <button
                key={candidate.id}
                type="button"
                role="option"
                aria-selected={false}
                className="flex w-full items-center gap-2 px-2.5 py-1.5 text-left text-sm hover:bg-muted"
                disabled={disabled}
                onClick={() => {
                  setPicked(candidate)
                  onChange(candidate.id, candidate)
                  setKeyword('')
                  setDebounced('')
                }}
              >
                <span className="shrink-0 font-mono text-xs text-muted-foreground">
                  {candidate.key}
                </span>
                <span className="min-w-0 flex-1 truncate font-medium text-foreground">
                  {candidate.title}
                </span>
                <span className="shrink-0 text-xs text-muted-foreground">
                  {pmCodeLabel('taskType', candidate.type)}
                </span>
              </button>
            ))
          )}
        </div>
      )}
    </div>
  )
}
