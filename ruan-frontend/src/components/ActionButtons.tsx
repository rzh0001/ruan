'use client'

import { Plus, RefreshCw, Download, Upload } from 'lucide-react'
import { Button } from '@/components/ui/button'

/**
 * 通用操作按钮组件
 * 
 * 简单的按钮组合，避免重复代码
 */

interface ActionButtonsProps {
  onAdd?: () => void
  onRefresh?: () => void
  onImport?: () => void
  onExport?: () => void
  loading?: boolean
  showImport?: boolean
  showExport?: boolean
}

export function ActionButtons({
  onAdd,
  onRefresh,
  onImport,
  onExport,
  loading,
  showImport = false,
  showExport = false,
}: ActionButtonsProps) {
  return (
    <div className="flex items-center gap-2">
      {onAdd && (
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
      
      {showImport && onImport && (
        <Button variant="outline" onClick={onImport}>
          <Upload className="h-4 w-4" />
          导入
        </Button>
      )}
      
      {showExport && onExport && (
        <Button variant="outline" onClick={onExport}>
          <Download className="h-4 w-4" />
          导出
        </Button>
      )}
    </div>
  )
}