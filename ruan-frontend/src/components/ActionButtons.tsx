'use client'

import { Plus, RefreshCw, Download, Upload } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { usePermission } from '@/hooks/usePermission'

/**
 * 通用操作按钮组件
 *
 * 简单的按钮组合，避免重复代码。
 * 权限码 props 缺省时按 fail-closed 不渲染对应按钮，避免未来调用点漏传导致越权显示。
 */

interface ActionButtonsProps {
  onAdd?: () => void
  onRefresh?: () => void
  onImport?: () => void
  onExport?: () => void
  loading?: boolean
  showImport?: boolean
  showExport?: boolean
  /** 新增权限码，如 system:account:create */
  addPermission?: string
  /** 导入权限码（不传时回退到 addPermission） */
  importPermission?: string
  /** 导出权限码，如 system:account:export */
  exportPermission?: string
}

export function ActionButtons({
  onAdd,
  onRefresh,
  onImport,
  onExport,
  loading,
  showImport = false,
  showExport = false,
  addPermission,
  importPermission,
  exportPermission,
}: ActionButtonsProps) {
  const { hasPermission } = usePermission()

  // fail-closed：权限码缺省（空字符串）时 hasPermission 返回 false，不渲染对应按钮
  const canAdd = hasPermission(addPermission ?? '')
  const canImport =
    !showImport || hasPermission((importPermission || addPermission) ?? '')
  const canExport = !showExport || hasPermission(exportPermission ?? '')

  return (
    <div className="flex items-center gap-2">
      {onAdd && canAdd && (
        <Button onClick={onAdd}>
          <Plus className="h-4 w-4" />
          新增
        </Button>
      )}

      {onRefresh && (
        <Button variant="outline" onClick={onRefresh} disabled={loading}>
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
          刷新
        </Button>
      )}

      {showImport && onImport && canImport && (
        <Button variant="outline" onClick={onImport}>
          <Upload className="h-4 w-4" />
          导入
        </Button>
      )}

      {showExport && onExport && canExport && (
        <Button variant="outline" onClick={onExport}>
          <Download className="h-4 w-4" />
          导出
        </Button>
      )}
    </div>
  )
}
