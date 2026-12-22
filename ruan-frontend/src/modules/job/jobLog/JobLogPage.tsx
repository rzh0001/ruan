'use client'

import dynamic from 'next/dynamic'

import { ActionButtons } from '@/components/ActionButtons'
import { Button } from '@/components/ui/button'
import { Can } from '@/components/Can'
import { useCrudPage } from '@/hooks/useCrudPage'
import { useRouter } from 'next/navigation'

import { jobLogApi, type JobLog } from './jobLog.data'
import type { JobLogListPanel as JobLogListPanelType } from './JobLogListPanel'

const ListPanel = dynamic(
  () => import('./JobLogListPanel').then((m) => m.JobLogListPanel),
  { ssr: false },
) as typeof JobLogListPanelType

/**
 * 定时任务日志页：只读（查询/详情/导出/运行日志入口）。
 * 日志只增不改不删——不提供删除/清空入口（后端删除接口已移除）。
 */
export function JobLogPage() {
  const router = useRouter()

  const {
    handleRefresh,
    handleExport,
  } = useCrudPage<JobLog, never, never>(
    {
      create: { mutateAsync: async () => undefined, isPending: false },
      update: { mutateAsync: async () => undefined, isPending: false },
      del: { mutateAsync: async () => undefined, isPending: false },
    },
    {
      entityName: '任务日志',
      queryKey: 'jobLog',
      exportApi: () => jobLogApi.export({}),
    },
  )

  return (
    <div className="h-full flex flex-col">
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">定时任务日志</h1>
        <div className="flex items-center gap-2">
          <Can code="job:jobLog:logView">
            <Button variant="outline" onClick={() => router.push('/job/runtime-log')}>
              查看运行日志
            </Button>
          </Can>
          <ActionButtons
            onRefresh={handleRefresh}
            onExport={handleExport}
            showExport
            exportPermission="job:jobLog:export"
          />
        </div>
      </div>

      <div className="flex-1 min-h-0 py-2 px-4">
        <ListPanel />
      </div>
    </div>
  )
}
