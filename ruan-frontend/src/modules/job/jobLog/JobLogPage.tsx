'use client'

import dynamic from 'next/dynamic'
import { AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from '@/components/ui/alert-dialog'
import { useState } from 'react'

import { ActionButtons } from '@/components/ActionButtons'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { Button } from '@/components/ui/button'
import { Can } from '@/components/Can'
import { useCrudPage } from '@/hooks/useCrudPage'
import { useRouter } from 'next/navigation'

import { jobLogApi, useClearJobLogs, type JobLog } from './jobLog.data'
import type { JobLogListPanel as JobLogListPanelType } from './JobLogListPanel'

const ListPanel = dynamic(
  () => import('./JobLogListPanel').then((m) => m.JobLogListPanel),
  { ssr: false },
) as typeof JobLogListPanelType

export function JobLogPage() {
  const router = useRouter()
  const [clearOpen, setClearOpen] = useState(false)
  const clearMutation = useClearJobLogs()

  const {
    deleteDialog,
    handleDelete,
    confirmDelete,
    handleRefresh,
    handleExport,
  } = useCrudPage<JobLog, never, never>(
    {
      create: { mutateAsync: async () => undefined, isPending: false },
      update: { mutateAsync: async () => undefined, isPending: false },
      del: { mutateAsync: (id) => jobLogApi.delete(id), isPending: false },
    },
    {
      entityName: '任务日志',
      queryKey: 'jobLog',
      exportApi: () => jobLogApi.export({}),
    },
  )

  const handleClearConfirm = async () => {
    try {
      await clearMutation.mutateAsync()
      setClearOpen(false)
    } catch (error) {
      console.error('清空任务日志失败:', error)
    }
  }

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
          <Can code="job:jobLog:delete">
            <Button variant="outline" onClick={() => setClearOpen(true)}>
              清空日志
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
        <ListPanel onDelete={handleDelete} />
      </div>

      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={false}
        getRecordName={(item) => `${item.jobName} · ${item.startTime ?? item.id}`}
      />

      <AlertDialog open={clearOpen} onOpenChange={setClearOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认清空任务日志</AlertDialogTitle>
            <AlertDialogDescription>
              该操作会删除当前全部任务日志，且不可恢复。确定继续吗？
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel disabled={clearMutation.isPending}>取消</AlertDialogCancel>
            <AlertDialogAction
              onClick={(event) => {
                event.preventDefault()
                void handleClearConfirm()
              }}
              disabled={clearMutation.isPending}
              className="bg-destructive hover:bg-destructive/90"
            >
              {clearMutation.isPending ? '清空中...' : '确定清空'}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}
