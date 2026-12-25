'use client'

import { useState } from 'react'
import { Copy, ShieldAlert } from 'lucide-react'
import { toast } from 'sonner'

import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import type { UserApiKeyCreatedVO } from './apiKey.types'

interface OneTimeSecretDialogProps {
  /** 创建/轮换响应；非空时弹窗打开；null 关闭并清空 secret */
  data: UserApiKeyCreatedVO | null
  /** 点击「我已保存」关闭后的回调（父层据此清空 secret 并刷新列表） */
  onClose: () => void
}

/**
 * 一次性 Secret 弹窗（创建成功 / 轮换成功共用）。
 *
 * - 展示 key（公开标识）与 secret（仅此一次返回，明文只在此出现）。
 * - 「我已保存」是唯一关闭入口：禁用遮罩点击 / ESC，防止误关后 secret 丢失。
 * - 关闭后父层清空 data，secret 不再保留在页面状态。
 */
export function OneTimeSecretDialog({ data, onClose }: OneTimeSecretDialogProps) {
  const [copied, setCopied] = useState<'key' | 'secret' | null>(null)

  // 数据变化（打开/切换）时重置复制提示（渲染期根据 prop 调整 state，避免 effect 内 setState）
  const [prevData, setPrevData] = useState<UserApiKeyCreatedVO | null>(data)
  if (data !== prevData) {
    setPrevData(data)
    setCopied(null)
  }

  const copy = async (text: string, field: 'key' | 'secret', label: string) => {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(field)
      toast.success(`${label} 已复制`)
    } catch {
      toast.error('复制失败，请手动选择复制')
    }
  }

  const open = data !== null
  return (
    <Dialog
      open={open}
      // 禁用遮罩点击 / ESC 关闭：只能通过「我已保存」按钮关闭（由 DialogContent 拦截 onOpenChange）
      onOpenChange={(next) => {
        if (!next) {
          // 用户点击遮罩/ESC —— 保持打开（不允许误关导致 secret 丢失）
          return
        }
      }}
    >
      <DialogContent
        className="max-w-xl"
        showCloseButton={false}
        onEscapeKeyDown={(e) => e.preventDefault()}
        onInteractOutside={(e) => e.preventDefault()}
      >
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <ShieldAlert className="size-5 text-chart-5" />
            API 密钥已生成
          </DialogTitle>
          <DialogDescription>请立即复制并妥善保存以下信息</DialogDescription>
        </DialogHeader>

        <div className="space-y-4">
          <div className="rounded-(--radius-ui-dialog) border border-destructive/40 bg-destructive/10 px-3 py-2 text-sm text-destructive">
            secret 仅显示一次，关闭后无法再次查看，请立即妥善保存。
          </div>

          <div className="space-y-3">
            <div>
              <div className="mb-1 text-xs text-muted-foreground">公开标识 Key（pk_...）</div>
              <div className="flex items-start justify-between gap-2 rounded-(--radius-ui-input) border border-border bg-muted/40 px-3 py-2">
                <code data-testid="one-time-key" className="break-all font-mono text-sm">
                  {data?.key}
                </code>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => data && copy(data.key, 'key', 'Key')}
                  aria-label="复制 Key"
                >
                  <Copy className="size-3.5" />
                  {copied === 'key' ? '已复制' : '复制'}
                </Button>
              </div>
            </div>

            <div>
              <div className="mb-1 text-xs text-muted-foreground">
                Secret（sk_...，仅此一次可见，禁止落日志/审计）
              </div>
              <div className="flex items-start justify-between gap-2 rounded-(--radius-ui-input) border border-border bg-muted/40 px-3 py-2">
                <code data-testid="one-time-secret" className="break-all font-mono text-sm">
                  {data?.secret}
                </code>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => data && copy(data.secret, 'secret', 'Secret')}
                  aria-label="复制 Secret"
                >
                  <Copy className="size-3.5" />
                  {copied === 'secret' ? '已复制' : '复制'}
                </Button>
              </div>
            </div>
          </div>

          {data && data.allowedPermissionCodes && data.allowedPermissionCodes.length > 0 && (
            <div className="text-xs text-muted-foreground">
              已授权接口权限：{data.allowedPermissionCodes.join('、')}
            </div>
          )}
        </div>

        <DialogFooter>
          <Button type="button" onClick={onClose}>
            我已保存
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
