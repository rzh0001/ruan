'use client'

import { usePermission } from '@/hooks/usePermission'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import {
  type ActionMenuProps,
  resolveActionItems,
} from './ActionMenu'

/**
 * 详情页底部的明确操作按钮组。
 *
 * 与列表行的 ActionMenu 共用同一份操作配置（ActionMenuProps）和解析逻辑
 * （resolveActionItems）：页面只需维护一份操作定义，列表下拉与详情按钮自动同步。
 *
 * 差异仅在于呈现：
 * - 排除「查看详情」项——当前已经在详情里，再显示"查看详情"没有意义；
 * - 平铺为明确按钮，而非折叠进 "⋯" 下拉。
 */
interface DetailActionButtonsProps<T> extends ActionMenuProps<T> {
  /** 点击任意操作前先执行，用于关闭详情弹窗。 */
  onBeforeAction?: () => void
}

export function DetailActionButtons<T>({
  onBeforeAction,
  ...actionProps
}: DetailActionButtonsProps<T>) {
  const { hasPermission } = usePermission()

  const actions = resolveActionItems(actionProps, hasPermission).filter(
    (action) => action.key !== 'view',
  )

  if (actions.length === 0) return null

  return (
    <div className="flex flex-wrap items-center justify-end gap-2">
      {actions.map((action) => (
        <Button
          key={action.key}
          type="button"
          size="sm"
          variant="outline"
          disabled={action.disabled}
          onClick={() => {
            onBeforeAction?.()
            action.onClick()
          }}
          className={cn(action.danger && 'text-destructive hover:text-destructive')}
        >
          {action.icon}
          {action.label}
        </Button>
      ))}
    </div>
  )
}
