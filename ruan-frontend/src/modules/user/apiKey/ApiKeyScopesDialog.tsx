'use client'

import { useState } from 'react'

import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { ApiKeyPermissionPicker } from './ApiKeyPermissionPicker'
import type { ApiKeyPermissionOption, UserApiKeyVO } from './apiKey.types'

interface ApiKeyScopesDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** 要编辑的 Key（null 表示未打开） */
  target: UserApiKeyVO | null
  /** 当前账户可达的接口权限（来自 GET /api/user/apikey/scopes；可能为空） */
  availablePermissions: ApiKeyPermissionOption[]
  /** 保存回调（传入允许的接口权限码列表） */
  onSave: (allowedPermissionCodes: string[]) => Promise<void> | void
  loading?: boolean
}

/**
 * 修改接口权限弹窗：
 * - checkbox 列表只来自后端返回的账户可达码；当前 key 的 allowedPermissionCodes 预选中；
 * - 账号权限回收后不再可达的旧码不展示，保存时不会写入（避免 403 提权）；
 * - 空集表示不允许任何接口（fail-closed）。
 */
export function ApiKeyScopesDialog({
  open,
  onOpenChange,
  target,
  availablePermissions,
  onSave,
  loading = false,
}: ApiKeyScopesDialogProps) {
  const [selected, setSelected] = useState<string[]>([])

  // 打开/切换目标时用当前 key 的 allowedPermissionCodes 与可达码交集初始化选中
  const [prevTarget, setPrevTarget] = useState<UserApiKeyVO | null>(null)
  const [prevOpen, setPrevOpen] = useState(false)
  if (open !== prevOpen || target !== prevTarget) {
    setPrevOpen(open)
    setPrevTarget(target)
    if (open) {
      const reachable = new Set(availablePermissions.map((p) => p.code))
      setSelected((target?.allowedPermissionCodes ?? []).filter((code) => reachable.has(code)))
    }
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    await onSave(selected)
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-xl">
        <DialogHeader>
          <DialogTitle>修改接口权限</DialogTitle>
          <DialogDescription>
            {target ? `为「${target.name}」设置允许调用的接口权限码（上限为账户实际可达码）。` : '设置允许调用的接口权限码。'}
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="space-y-4">
          <ApiKeyPermissionPicker
            options={availablePermissions}
            selected={selected}
            onChange={setSelected}
          />

          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)} disabled={loading}>
              取消
            </Button>
            <Button type="submit" disabled={loading}>
              {loading ? '保存中...' : '保存'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
