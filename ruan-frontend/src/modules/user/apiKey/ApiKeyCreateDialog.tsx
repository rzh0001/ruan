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
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { DateTimePicker } from '@/components/ui/date-time-picker'
import { toApiDateTime } from '@/modules/commons/utils/date-utils'
import { ApiKeyPermissionPicker } from './ApiKeyPermissionPicker'
import type { ApiKeyPermissionOption, UserApiKeyCreateDto } from './apiKey.types'

interface ApiKeyCreateDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** 当前账户实际可达的接口权限（来自 GET /api/user/apikey/scopes；可能为空） */
  availablePermissions: ApiKeyPermissionOption[]
  /** 提交回调（返回 Promise；父层负责调用接口与错误提示） */
  onSubmit: (data: UserApiKeyCreateDto) => Promise<void> | void
  /** 提交中（禁用按钮） */
  loading?: boolean
}

/** 名称最大长度（与后端 UserApiKeyCreateDto @Size(max=100) 对齐）。 */
const NAME_MAX_LENGTH = 100

/**
 * 创建 API 密钥弹窗：
 * - 名称必填（trim、≤100）；
 * - 接口权限多选（只展示后端返回的账户可达码；空集表示不允许任何接口，所有接口 403）；
 * - 过期时间可选（datetime-local，空=永不过期；经 toApiDateTime 转为 yyyy-MM-dd HH:mm:ss，与后端 LocalDateTime 兼容）。
 */
export function ApiKeyCreateDialog({
  open,
  onOpenChange,
  availablePermissions,
  onSubmit,
  loading = false,
}: ApiKeyCreateDialogProps) {
  const [name, setName] = useState('')
  const [allowedPermissionCodes, setAllowedPermissionCodes] = useState<string[]>([])
  const [expiresAt, setExpiresAt] = useState('')
  const [error, setError] = useState<string | null>(null)

  // 每次打开重置表单：渲染期根据 prop 调整 state（避免 effect 里 setState 造成级联渲染）
  const [prevOpen, setPrevOpen] = useState(false)
  if (open !== prevOpen) {
    setPrevOpen(open)
    if (open) {
      setName('')
      setAllowedPermissionCodes([])
      setExpiresAt('')
      setError(null)
    }
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    const trimmed = name.trim()
    if (!trimmed) {
      setError('请输入名称')
      return
    }
    if (trimmed.length > NAME_MAX_LENGTH) {
      setError(`名称长度不能超过 ${NAME_MAX_LENGTH}`)
      return
    }
    setError(null)
    // datetime-local 值经共享转换函数统一为后端 LocalDateTime 格式 yyyy-MM-dd HH:mm:ss；空值 = 永不过期
    const normalizedExpiresAt = toApiDateTime(expiresAt) ?? null
    const payload: UserApiKeyCreateDto = {
      name: trimmed,
      allowedPermissionCodes,
      expiresAt: normalizedExpiresAt,
    }
    await onSubmit(payload)
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-xl">
        <DialogHeader>
          <DialogTitle>创建 API 密钥</DialogTitle>
          <DialogDescription>
            密钥归属当前登录账户，仅本人可见与管理；secret 仅在创建成功后显示一次。
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-1.5">
            <Label htmlFor="api-key-name">
              名称 <span className="text-destructive">*</span>
            </Label>
            <Input
              id="api-key-name"
              value={name}
              maxLength={NAME_MAX_LENGTH}
              onChange={(e) => setName(e.target.value)}
              placeholder="请输入 Key 名称/用途"
              autoFocus
            />
          </div>

          <div className="space-y-1.5">
            <Label>接口权限（可多选，上限为账户实际持有且 API Key 可达的权限码）</Label>
            <ApiKeyPermissionPicker
              options={availablePermissions}
              selected={allowedPermissionCodes}
              onChange={setAllowedPermissionCodes}
            />
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="api-key-expires">过期时间（可选，留空 = 永不过期）</Label>
            <DateTimePicker
              id="api-key-expires"
              type="datetime-local"
              step={1}
              value={expiresAt}
              onChange={(e) => setExpiresAt(e.target.value)}
              allowClear
            />
          </div>

          {error && (
            <p role="alert" className="text-sm text-destructive">
              {error}
            </p>
          )}

          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)} disabled={loading}>
              取消
            </Button>
            <Button type="submit" disabled={loading}>
              {loading ? '创建中...' : '创建'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
