'use client'

import { useMemo, useState } from 'react'

import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Label } from '@/components/ui/label'
import type { UserApiKeyVO } from './apiKey.types'

interface ApiKeyScopesDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** 要编辑的 Key（null 表示未打开） */
  target: UserApiKeyVO | null
  /** 已注册 scope 列表（来自 GET /api/user/apikey/scopes；可能为空） */
  availableScopes: string[]
  /** 保存回调（传入规范化后的 scope 列表） */
  onSave: (scopes: string[]) => Promise<void> | void
  loading?: boolean
}

/**
 * 编辑 scope 弹窗：
 * - checkbox 列表来自已注册 scope；当前 key 的 scopes 预选中；
 * - 若当前 scopes 含未注册值，也显示出来并可取消（便于清理历史值）；
 * - 已注册列表为空时仍可保存（清空 scopes）。
 */
export function ApiKeyScopesDialog({
  open,
  onOpenChange,
  target,
  availableScopes,
  onSave,
  loading = false,
}: ApiKeyScopesDialogProps) {
  const [selected, setSelected] = useState<string[]>([])

  // 打开/切换目标时用当前 key 的 scopes 初始化选中（渲染期根据 prop 调整 state，避免 effect 内 setState）
  const [prevTarget, setPrevTarget] = useState<UserApiKeyVO | null>(null)
  const [prevOpen, setPrevOpen] = useState(false)
  if (open !== prevOpen || target !== prevTarget) {
    setPrevOpen(open)
    setPrevTarget(target)
    if (open) {
      setSelected(target?.scopes ? [...target.scopes] : [])
    }
  }

  // 已注册 + 当前值中未注册的：合并成有序选项（未注册项附带标记）
  const options = useMemo(() => {
    const registered = new Set(availableScopes)
    const merged = new Set<string>([...availableScopes, ...selected])
    return [...merged].sort().map((scope) => ({
      scope,
      registered: registered.has(scope),
    }))
  }, [availableScopes, selected])

  const toggle = (scope: string, checked: boolean) => {
    setSelected((prev) => (checked ? [...new Set([...prev, scope])] : prev.filter((s) => s !== scope)))
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    await onSave(selected)
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-xl">
        <DialogHeader>
          <DialogTitle>修改 Scope</DialogTitle>
          <DialogDescription>
            {target ? `为「${target.name}」设置允许访问的业务 scope（技术白名单，不授予业务权限）。` : '设置允许访问的 scope。'}
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="space-y-4">
          {options.length === 0 ? (
            <p className="text-sm text-muted-foreground" data-testid="scopes-empty-hint">
              当前系统未注册任何业务 scope，保存后将清空该密钥的 scope。
            </p>
          ) : (
            <div className="flex max-h-60 flex-col gap-2 overflow-y-auto rounded-(--radius-ui-input) border border-border p-2">
              {options.map(({ scope, registered }) => {
                const checked = selected.includes(scope)
                return (
                  <Label key={scope} className="flex cursor-pointer items-center gap-2 text-sm">
                    <Checkbox
                      checked={checked}
                      onCheckedChange={(value) => toggle(scope, value === true)}
                      aria-label={scope}
                    />
                    <span className="font-mono">{scope}</span>
                    {!registered && (
                      <span className="text-xs text-muted-foreground">（未注册）</span>
                    )}
                  </Label>
                )
              })}
            </div>
          )}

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
