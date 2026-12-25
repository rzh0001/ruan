'use client'

import { useCallback, useState } from 'react'

import { ColumnControl } from '@/components/ColumnControl'
import { ActionMenu } from '@/components/ActionMenu'
import type { ActionMenuItem } from '@/components/ActionMenu'
import { DataTable } from '@/components/DataTable'
import type { TableColumn } from '@/components/DataTable'
import { Pagination } from '@/components/Pagination'
import { SearchForm } from '@/components/SearchForm'
import type { SearchField } from '@/components/SearchForm'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Ban, RefreshCw, Settings } from 'lucide-react'
import { formatDateTime } from '@/modules/commons/utils/date-utils'
import type { UserApiKeyVO } from './apiKey.types'

/** 是否已过期：未吊销且有 expiresAt 且已过期。 */
export function isExpired(key: UserApiKeyVO, now: number = Date.now()): boolean {
  if (!key.expiresAt) return false
  const t = new Date(key.expiresAt).getTime()
  return !Number.isNaN(t) && t < now
}

/** 状态标签：已吊销优先，其次已过期，否则正常。 */
export function statusOf(key: UserApiKeyVO, now: number = Date.now()): 'revoked' | 'expired' | 'active' {
  if (Number(key.revoked) === 1) return 'revoked'
  if (isExpired(key, now)) return 'expired'
  return 'active'
}

const SEARCH_FIELDS: SearchField[] = [
  { key: 'name', label: '名称', type: 'text', placeholder: '请输入 Key 名称' },
]

const DEFAULT_COLUMNS: TableColumn[] = [
  { key: 'name', label: '名称', visible: true, width: '140px' },
  { key: 'key', label: 'Key', visible: true, width: '200px' },
  { key: 'allowedPermissionCodes', label: '接口权限', visible: true, width: '' },
  { key: 'status', label: '状态', visible: true, width: '80px' },
  { key: 'lastUsedAt', label: '最近使用', visible: true, width: '165px' },
  { key: 'expiresAt', label: '过期时间', visible: true, width: '165px' },
  { key: 'created', label: '创建时间', visible: true, width: '165px' },
]

interface ApiKeyListPanelProps {
  data: UserApiKeyVO[]
  total: number
  loading: boolean
  error: Error | null
  /** 查询参数变化回调（搜索/分页） */
  onParamsChange: (params: Record<string, unknown>) => void
  queryParams: Record<string, unknown>
  /** 创建按钮/搜索区外的操作 */
  onCreate: () => void
  onEditScopes: (key: UserApiKeyVO) => void
  onRotate: (key: UserApiKeyVO) => void
  onRevoke: (key: UserApiKeyVO) => void
}

/**
 * API 密钥列表区：搜索（名称）+ 列控制 + DataTable（分页作为 footer）+ 行操作。
 * 空态/加载/错误由 DataTable 内置 DataState 渲染；无数据时显示专用空态提示。
 */
export function ApiKeyListPanel({
  data,
  total,
  loading,
  error,
  onParamsChange,
  queryParams,
  onCreate,
  onEditScopes,
  onRotate,
  onRevoke,
}: ApiKeyListPanelProps) {
  const [visibleColumns, setVisibleColumns] = useState<TableColumn[]>(DEFAULT_COLUMNS)

  const handleSearch = useCallback(
    (values: Record<string, unknown>) => {
      onParamsChange({ ...values, pageNum: 1 })
    },
    [onParamsChange],
  )

  const handleReset = useCallback(() => {
    onParamsChange({ name: '', pageNum: 1, pageSize: Number(queryParams.pageSize) || 10 })
  }, [onParamsChange, queryParams.pageSize])

  const renderCell = (record: UserApiKeyVO, columnKey: string) => {
    switch (columnKey) {
      case 'name':
        return <span className="font-medium">{record.name || '—'}</span>
      case 'key':
        return <code className="font-mono text-xs">{record.key}</code>
      case 'allowedPermissionCodes':
        return record.allowedPermissionCodes && record.allowedPermissionCodes.length > 0 ? (
          <div className="flex flex-wrap justify-center gap-1">
            {record.allowedPermissionCodes.map((code) => (
              <Badge key={code} variant="secondary" className="font-mono text-[11px]">
                {code}
              </Badge>
            ))}
          </div>
        ) : (
          <span className="text-muted-foreground">无</span>
        )
      case 'status': {
        const status = statusOf(record)
        if (status === 'revoked') return <Badge variant="destructive">已吊销</Badge>
        if (status === 'expired') return <Badge variant="secondary">已过期</Badge>
        return <Badge variant="success">正常</Badge>
      }
      case 'lastUsedAt':
        return record.lastUsedAt ? formatDateTime(record.lastUsedAt) : <span className="text-muted-foreground">未使用</span>
      case 'expiresAt':
        return record.expiresAt ? formatDateTime(record.expiresAt) : <span className="text-muted-foreground">永不过期</span>
      case 'created':
        return record.created ? formatDateTime(record.created) : '—'
      default:
        return '—'
    }
  }

  const renderActions = (record: UserApiKeyVO) => {
    const revoked = Number(record.revoked) === 1
    // 已吊销：所有操作禁用；已过期（未吊销）：禁止轮换/改接口权限（后端 rotate 原样复制旧 expiresAt，
    // 轮换出来仍是立即过期的 key，secret 一次性显示无法补救），仅允许吊销
    const expired = !revoked && statusOf(record) === 'expired'
    const items: ActionMenuItem[] = [
      {
        key: 'scopes',
        label: '改接口权限',
        icon: <Settings className="h-4 w-4" />,
        onClick: () => onEditScopes(record),
        disabled: revoked || expired,
      },
      {
        key: 'rotate',
        label: '轮换',
        icon: <RefreshCw className="h-4 w-4" />,
        onClick: () => onRotate(record),
        disabled: revoked || expired,
      },
      {
        key: 'revoke',
        label: '吊销',
        icon: <Ban className="h-4 w-4" />,
        onClick: () => onRevoke(record),
        danger: true,
        disabled: revoked,
      },
    ]
    return (
      <ActionMenu
        record={record}
        customActions={items}
        showView={false}
        showEdit={false}
        showDelete={false}
      />
    )
  }

  return (
    <div className="flex h-full flex-col">
      <div className="mb-2 shrink-0">
        <SearchForm
          fields={SEARCH_FIELDS}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleSearch}
          onReset={handleReset}
          loading={false}
          defaultVisibleCount={1}
          extraButtons={
            <div className="flex items-center gap-2">
              <ColumnControl
                columns={visibleColumns.map((col) => ({
                  key: col.key,
                  label: col.label,
                  visible: col.visible,
                }))}
                onColumnChange={(updatedColumns) => {
                  setVisibleColumns((prev) =>
                    prev.map((col) => {
                      const updated = updatedColumns.find((c) => c.key === col.key)
                      return updated ? { ...col, visible: updated.visible } : col
                    }),
                  )
                }}
              />
              <Button type="button" onClick={onCreate}>
                创建 API 密钥
              </Button>
            </div>
          }
        />
      </div>

      <div>
        <DataTable
          data={data}
          columns={visibleColumns}
          loading={loading}
          error={error}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
          showSelection={false}
          emptyText="暂无 API 密钥，点击「创建 API 密钥」生成一个"
          scrollMode="auto"
          footer={
            <Pagination
              current={Number(queryParams.pageNum) || 1}
              pageSize={Number(queryParams.pageSize) || 10}
              total={total}
              onPageChange={(pageNum: number) => onParamsChange({ pageNum })}
              onPageSizeChange={(pageSize: number) => onParamsChange({ pageNum: 1, pageSize })}
            />
          }
        />
      </div>
    </div>
  )
}
