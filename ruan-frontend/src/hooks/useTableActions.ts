import { useState, useCallback } from 'react'
import { toast } from 'sonner'

/**
 * 表格操作 Hook
 * 封装常见的表格操作逻辑
 */
export function useTableActions<T extends { id: number }>() {
  // 批量删除对话框状态
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 处理批量删除
  const handleBatchDelete = useCallback((selectedIds: number[]) => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    setBatchDeleteDialogOpen(true)
  }, [])

  // 确认批量删除
  const confirmBatchDelete = useCallback(async (
    selectedIds: number[],
    batchDeleteFn: (ids: number[]) => Promise<any>,
    clearSelection: () => void
  ) => {
    try {
      await batchDeleteFn(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }, [])

  return {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete,
    confirmBatchDelete
  }
}