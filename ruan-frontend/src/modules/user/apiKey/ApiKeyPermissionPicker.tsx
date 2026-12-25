'use client'

import { useMemo } from 'react'

import { Checkbox } from '@/components/ui/checkbox'
import { Label } from '@/components/ui/label'
import { CROSS_PROJECT_PERMISSION_HINT, DOMAIN_LABELS, PERMISSION_SOURCE_HINT } from './apiKey.constants'
import type { ApiKeyPermissionOption } from './apiKey.types'

interface ApiKeyPermissionPickerProps {
  /** 后端返回的当前账户实际可达接口权限（只展示此列表） */
  options: ApiKeyPermissionOption[]
  /** 已选权限码 */
  selected: string[]
  /** 勾选变化回调 */
  onChange: (codes: string[]) => void
}

/** 按权限域（系统域/项目域）+ 模块分组，保持后端顺序内的稳定排序。 */
export function groupPermissionOptions(options: ApiKeyPermissionOption[]) {
  const groups = new Map<string, ApiKeyPermissionOption[]>()
  for (const option of [...options].sort((a, b) =>
    (a.domain === 'system' ? 0 : 1) - (b.domain === 'system' ? 0 : 1)
    || a.module.localeCompare(b.module)
    || a.code.localeCompare(b.code))) {
    const key = `${option.domain}:${option.module}`
    const list = groups.get(key) ?? []
    list.push(option)
    groups.set(key, list)
  }
  return [...groups.entries()]
}

/**
 * API Key「接口权限」多选列表：只展示后端返回的账户可达码，含权限码 + 中文名/描述 + 分组，
 * 并明示跨项目并集上限与权限来源。
 */
export function ApiKeyPermissionPicker({ options, selected, onChange }: ApiKeyPermissionPickerProps) {
  const groups = useMemo(() => groupPermissionOptions(options), [options])

  const toggle = (code: string, checked: boolean) => {
    onChange(checked ? [...new Set([...selected, code])] : selected.filter((item) => item !== code))
  }

  return (
    <div className="space-y-2">
      <p className="text-xs text-muted-foreground">{CROSS_PROJECT_PERMISSION_HINT}；{PERMISSION_SOURCE_HINT}。</p>
      {groups.length === 0 ? (
        <p className="text-sm text-muted-foreground" data-testid="permission-empty-hint">
          当前账户无可用接口权限，可创建不允许任何接口的密钥（所有接口将被拒绝）。
        </p>
      ) : (
        <div className="flex max-h-60 flex-col gap-2 overflow-y-auto rounded-(--radius-ui-input) border border-border p-2">
          {groups.map(([key, items]) => {
            const [domain, module] = key.split(':')
            return (
              <div key={key} className="space-y-1">
                <div className="text-xs font-medium text-muted-foreground">
                  {DOMAIN_LABELS[domain as 'system' | 'project'] ?? domain} · {module}
                </div>
                {items.map((option) => {
                  const checked = selected.includes(option.code)
                  return (
                    <Label key={option.code} className="flex cursor-pointer items-start gap-2 text-sm">
                      <Checkbox
                        checked={checked}
                        onCheckedChange={(value) => toggle(option.code, value === true)}
                        aria-label={option.code}
                      />
                      <span className="flex flex-col">
                        <span className="flex items-center gap-2">
                          <span className="font-medium">{option.name}</span>
                          <code className="font-mono text-xs text-muted-foreground">{option.code}</code>
                        </span>
                        {option.description && (
                          <span className="text-xs text-muted-foreground">{option.description}</span>
                        )}
                      </span>
                    </Label>
                  )
                })}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
