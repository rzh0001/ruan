'use client'

import { useMemo, useState } from 'react'

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import {
  useApiKeyPage,
  useCreateApiKey,
  useAvailablePermissions,
  useRevokeApiKey,
  useRotateApiKey,
  useUpdateApiKeyAllowedPermissionCodes,
} from './apiKey.data'
import { ApiKeyCreateDialog } from './ApiKeyCreateDialog'
import { ApiKeyListPanel } from './ApiKeyListPanel'
import { ApiKeyScopesDialog } from './ApiKeyScopesDialog'
import { OneTimeSecretDialog } from './OneTimeSecretDialog'
import type { UserApiKeyCreateDto, UserApiKeyCreatedVO, UserApiKeyVO } from './apiKey.types'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import type { SearchField } from '@/components/SearchForm'

const SEARCH_FIELDS: SearchField[] = [
  { key: 'name', label: '名称', type: 'text', placeholder: '请输入 Key 名称' },
]

/**
 * 用户个人域「API 密钥」页面（自管：任意登录用户只能看到/管理自己的 Key）。
 *
 * 行为：
 * - 列表分页 + 名称搜索；列：名称 / Key（公开标识 pk_）/ 接口权限 / 状态 / 最近使用 / 过期时间 / 创建时间 / 操作；
 * - 创建 → POST → 一次性 Secret 弹窗（key+secret+仅显示一次警告；只能「我已保存」关闭）；
 * - 轮换确认 → POST rotate → 一次性 Secret 弹窗；
 * - 吊销确认 → DELETE → toast + 刷新；
 * - 改接口权限 → PUT → toast + 刷新；
 * - 错误用 toast 展示后端中文 message（如 409 并发修改请刷新后重试）。
 */
export function ApiKeyPage() {
  const { params: queryParams, updateParams } = useUrlSearchParams(SEARCH_FIELDS)
  const name = typeof queryParams.name === 'string' ? queryParams.name : ''
  const pageNum = Number(queryParams.pageNum) || 1
  const pageSize = Number(queryParams.pageSize) || 10

  const pageQuery = useApiKeyPage({ pageNum, pageSize, name: name || undefined })
  const permissionsQuery = useAvailablePermissions()

  const createMutation = useCreateApiKey()
  const rotateMutation = useRotateApiKey()
  const revokeMutation = useRevokeApiKey()
  const updatePermissionsMutation = useUpdateApiKeyAllowedPermissionCodes()

  const [createOpen, setCreateOpen] = useState(false)
  const [secretData, setSecretData] = useState<UserApiKeyCreatedVO | null>(null)
  const [scopesTarget, setScopesTarget] = useState<UserApiKeyVO | null>(null)
  const [rotateTarget, setRotateTarget] = useState<UserApiKeyVO | null>(null)
  const [revokeTarget, setRevokeTarget] = useState<UserApiKeyVO | null>(null)

  const records = pageQuery.data?.data?.records ?? []
  const total = pageQuery.data?.data?.totalRow ?? 0
  const availablePermissions = useMemo(() => permissionsQuery.data?.data ?? [], [permissionsQuery.data])

  const handleCreate = async (data: UserApiKeyCreateDto) => {
    try {
      const res = await createMutation.mutateAsync(data)
      setCreateOpen(false)
      if (res.data) {
        // 一次性 Secret 弹窗：仅在本次响应里拿到 secret
        setSecretData(res.data)
      }
    } catch {
      // 错误已由 mutation onError 用 toast 展示（后端中文 message）
    }
  }

  const handleRotateConfirm = async () => {
    if (!rotateTarget) return
    try {
      const res = await rotateMutation.mutateAsync(rotateTarget.id)
      setRotateTarget(null)
      if (res.data) {
        setSecretData(res.data)
      }
    } catch {
      // onError 已 toast
    }
  }

  const handleRevokeConfirm = async () => {
    if (!revokeTarget) return
    try {
      await revokeMutation.mutateAsync(revokeTarget.id)
    } catch {
      // 错误已由 useRevokeApiKey.onError 用 toast 展示（避免重复弹两次）
    } finally {
      setRevokeTarget(null)
    }
  }

  const handleSaveAllowedPermissionCodes = async (allowedPermissionCodes: string[]) => {
    if (!scopesTarget) return
    try {
      await updatePermissionsMutation.mutateAsync({ id: scopesTarget.id, allowedPermissionCodes })
      setScopesTarget(null)
    } catch {
      // onError 已 toast
    }
  }

  const handleSecretClose = () => {
    // 关闭后清空 secret（内存不再保留）并刷新列表
    setSecretData(null)
  }

  return (
    <div className="flex h-full flex-col">
      <div className="flex items-start justify-between gap-4 border-b border-border px-4 py-2">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">API 密钥</h1>
          <p className="mt-1 text-xs text-muted-foreground">
            账户个人的 API 凭证：供 agent / 脚本以 X-Api-Key + HMAC 签名调用；仅本人可见与可管，管理员也不能查看或管理他人的 Key。
          </p>
        </div>
      </div>

      <div className="min-h-0 flex-1 py-2 px-4">
        <ApiKeyListPanel
          data={records}
          total={total}
          loading={pageQuery.isLoading}
          error={(pageQuery.error as Error | null) ?? null}
          onParamsChange={updateParams}
          queryParams={queryParams}
          onCreate={() => setCreateOpen(true)}
          onEditScopes={(key) => setScopesTarget(key)}
          onRotate={(key) => setRotateTarget(key)}
          onRevoke={(key) => setRevokeTarget(key)}
        />
      </div>

      <ApiKeyCreateDialog
        open={createOpen}
        onOpenChange={setCreateOpen}
        availablePermissions={availablePermissions}
        onSubmit={handleCreate}
        loading={createMutation.isPending}
      />

      <OneTimeSecretDialog data={secretData} onClose={handleSecretClose} />

      <ApiKeyScopesDialog
        open={scopesTarget !== null}
        onOpenChange={(open) => {
          if (!open) setScopesTarget(null)
        }}
        target={scopesTarget}
        availablePermissions={availablePermissions}
        onSave={handleSaveAllowedPermissionCodes}
        loading={updatePermissionsMutation.isPending}
      />

      <AlertDialog open={rotateTarget !== null} onOpenChange={(open) => { if (!open) setRotateTarget(null) }}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认轮换 API 密钥？</AlertDialogTitle>
            <AlertDialogDescription>
              将生成新的一对 key/secret，旧 key 立即吊销且无法恢复；新 secret 仅显示一次。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel disabled={rotateMutation.isPending}>取消</AlertDialogCancel>
            <AlertDialogAction disabled={rotateMutation.isPending} onClick={(e) => { e.preventDefault(); void handleRotateConfirm() }}>
              {rotateMutation.isPending ? '轮换中...' : '确认轮换'}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      <AlertDialog open={revokeTarget !== null} onOpenChange={(open) => { if (!open) setRevokeTarget(null) }}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认吊销 API 密钥？</AlertDialogTitle>
            <AlertDialogDescription>
              吊销后该 key 立即失效且不可恢复（记录保留用于审计）。确定吊销「{revokeTarget?.name}」吗？
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel disabled={revokeMutation.isPending}>取消</AlertDialogCancel>
            <AlertDialogAction disabled={revokeMutation.isPending} onClick={(e) => { e.preventDefault(); void handleRevokeConfirm() }}>
              {revokeMutation.isPending ? '吊销中...' : '确认吊销'}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      {pageQuery.error != null && (
        <div role="alert" className="px-4 pb-2 text-sm text-destructive">
          加载 API 密钥失败：{(pageQuery.error as Error).message || '请稍后重试'}
          <Button type="button" variant="link" size="sm" onClick={() => void pageQuery.refetch()}>
            重试
          </Button>
        </div>
      )}
    </div>
  )
}
