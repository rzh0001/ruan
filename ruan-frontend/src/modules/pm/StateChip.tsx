'use client'

import type { PmTaskStateVO } from '@/modules/pm/project/project.data'

/**
 * 任务状态标签：名称与颜色均来自后端 /api/pm/project/{projectId}/statuses。
 * 不同项目可能覆盖同一 code 的显示名/颜色，必须按所属项目优先匹配项目覆盖行，
 * 再回退到全局模板行（projectId === null），避免跨项目列表串态。
 */
export function PmStateChip({
  code,
  states,
  projectId,
}: {
  code?: string | null
  states: PmTaskStateVO[]
  projectId?: string | null
}) {
  if (!code) return <span className="text-muted-foreground/50">—</span>
  const candidates = states.filter((item) => item.code === code)
  const state = candidates.find((item) => item.projectId === projectId)
    ?? candidates.find((item) => item.projectId === null)
    ?? candidates[0]
  return (
    <span className="inline-flex items-center gap-1.5 whitespace-nowrap">
      <span
        className="h-2 w-2 shrink-0 rounded-full"
        style={{ backgroundColor: state?.color || 'currentColor' }}
        aria-hidden="true"
      />
      {state?.name ?? code}
    </span>
  )
}
