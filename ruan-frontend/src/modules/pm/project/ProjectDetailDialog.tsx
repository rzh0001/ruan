'use client'

import type { ReactNode } from 'react'
import { RecordDetailDialog, type DetailTab } from '@/components/RecordDetailDialog'
import { pmDateTime } from '@/modules/pm/pm.shared'
import { useProjectDetail, type PmProjectVO } from './project.data'
import {
  ProjectPlansPanel,
  ProjectMembersPanel,
  ProjectJoinRequestsPanel,
  ProjectStatusesPanel,
} from './ProjectDetailPanels'

interface ProjectDetailDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  record: PmProjectVO | null
}

export function ProjectDetailDialog({
  open,
  onOpenChange,
  record,
}: ProjectDetailDialogProps) {
  const detail = useProjectDetail(open ? record?.id : null)
  const latest = detail.data?.data ?? record
  const version = latest?.version

  const tabs: DetailTab<PmProjectVO>[] = record
    ? [
        {
          key: 'basic',
          label: '基本信息',
          fields: [
            { label: '项目 KEY', key: 'key', mono: true, copyable: true },
            { label: '项目名称', key: 'name' },
            { label: '项目描述', key: 'description', span: 2 },
            { label: '仓库地址', key: 'repoUrl', span: 2, copyable: true },
            { label: '基线分支', key: 'baseBranch' },
            { label: '乐观锁版本', key: 'version' },
            { label: '创建时间', key: 'created', render: (r) => pmDateTime(r.created) },
            { label: '更新时间', key: 'updated', render: (r) => pmDateTime(r.updated) },
          ],
        },
        {
          key: 'plans',
          label: '计划',
          load: (r): Promise<ReactNode> => Promise.resolve(<ProjectPlansPanel projectId={r.id} />),
        },
        {
          key: 'members',
          label: '成员',
          load: (r): Promise<ReactNode> =>
            Promise.resolve(
              <ProjectMembersPanel projectId={r.id} projectVersion={version} />,
            ),
        },
        {
          key: 'joinRequests',
          label: '申请与邀请',
          load: (r): Promise<ReactNode> =>
            Promise.resolve(<ProjectJoinRequestsPanel projectId={r.id} />),
        },
        {
          key: 'statuses',
          label: '状态字典',
          load: (r): Promise<ReactNode> =>
            Promise.resolve(<ProjectStatusesPanel projectId={r.id} />),
        },
      ]
    : []

  return (
    <RecordDetailDialog<PmProjectVO>
      open={open}
      onOpenChange={onOpenChange}
      title="项目详情"
      record={latest}
      recordName={latest?.name}
      subtitle={latest ? `${latest.key}${latest.baseBranch ? ` · ${latest.baseBranch}` : ''}` : undefined}
      variant="tabs"
      width="80%"
      tabs={tabs}
    />
  )
}
