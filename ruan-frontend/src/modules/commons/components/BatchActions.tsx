'use client'

import { Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'

/**
 * 批量操作浮动条组件
 * 
 * 简单的批量操作 UI，当有选中项时显示
 */

interface BatchActionsProps {
  selectedCount: number
  onBatchDelete?: () => void
  onClearSelection?: () => void
  show?: boolean
}

export function BatchActions({
  selectedCount,
  onBatchDelete,
  onClearSelection,
  show = true,
}: BatchActionsProps) {
  if (!show || selectedCount === 0) {
    return null
  }

  return (
    <div className="fixed bottom-6 left-1/2 transform -translate-x-1/2 z-50">
      <div className="bg-white border border-gray-200 rounded-lg shadow-lg px-6 py-3 flex items-center gap-4">
        <span className="text-sm text-gray-600">
          已选择 {selectedCount} 项
        </span>
        
        <div className="flex items-center gap-2">
          {onBatchDelete && (
            <Button variant="outline" size="sm" onClick={onBatchDelete}>
              <Trash2 className="mr-2 h-4 w-4" />
              批量删除
            </Button>
          )}
          
          {onClearSelection && (
            <Button variant="outline" size="sm" onClick={onClearSelection}>
              取消选择
            </Button>
          )}
        </div>
      </div>
    </div>
  )
}