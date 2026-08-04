import { useState, useCallback } from 'react'
import { toast } from 'sonner'

/**
 * 表格操作 Hook
 * 封装常见的表格操作逻辑
 */
export function useTableActions() {
  // 批量删除对话框状态
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 处理批量删除
  const handleBatchDelete = useCallback((selectedIds: string[]) => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    setBatchDeleteDialogOpen(true)
  }, [])

  // 确认批量删除
  const confirmBatchDelete = useCallback(async (
    selectedIds: string[],
    batchDeleteFn: (ids: string[]) => Promise<unknown>,
    clearSelection: () => void
  ) => {
    try {
      await batchDeleteFn(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
    } catch (error) {
      console.error('批量删除操作失败:', error)
    }
  }, [])

  return {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete,
    confirmBatchDelete
  }
}