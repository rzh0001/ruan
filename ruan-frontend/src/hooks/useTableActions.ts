import { useState, useCallback, useRef } from 'react'
import { toast } from 'sonner'

/**
 * 表格操作 Hook
 * 封装常见的表格操作逻辑
 */
export function useTableActions() {
  // 批量删除对话框状态
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  /**
   * 受保护 ID 集合（如超级管理员 / 当前登录账户）。
   * 由页面在校验阶段计算后传入，确认删除时会二次过滤，避免"提示已跳过"却仍提交全量 ID 的问题。
   */
  const protectedIdsRef = useRef<Set<string>>(new Set())

  // 处理批量删除：先剔除受保护 ID，只有剩余可删项才打开确认对话框。
  const handleBatchDelete = useCallback((selectedIds: string[], protectedIds: string[] = []) => {
    protectedIdsRef.current = new Set(protectedIds)
    const deletableIds = selectedIds.filter((id) => !protectedIdsRef.current.has(id))

    if (protectedIds.length > 0 && deletableIds.length < selectedIds.length) {
      toast.warning('已跳过超级管理员或当前登录账户')
    }
    if (deletableIds.length === 0) {
      toast.warning('所选数据均不可删除')
      return
    }
    setBatchDeleteDialogOpen(true)
  }, [])

  // 确认批量删除：再次用受保护集合过滤，杜绝确认阶段绕过。
  const confirmBatchDelete = useCallback(async (
    selectedIds: string[],
    batchDeleteFn: (ids: string[]) => Promise<unknown>,
    clearSelection: () => void
  ) => {
    const deletableIds = selectedIds.filter((id) => !protectedIdsRef.current.has(id))
    if (deletableIds.length === 0) {
      toast.warning('所选数据均不可删除')
      setBatchDeleteDialogOpen(false)
      return
    }
    try {
      await batchDeleteFn(deletableIds)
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