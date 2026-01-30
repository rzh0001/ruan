import { useState, useCallback } from 'react'

/**
 * 选择状态管理 Hook
 * 用于表格的多选功能
 */
export function useSelection<T extends { id: number }>(data: T[]) {
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 全选/取消全选
  const selectAll = useCallback((checked: boolean) => {
    setSelectedIds(checked ? data.map(item => item.id) : [])
  }, [data])

  // 单选/取消单选
  const selectOne = useCallback((id: number, checked: boolean) => {
    setSelectedIds(prev => 
      checked ? [...prev, id] : prev.filter(selectedId => selectedId !== id)
    )
  }, [])

  // 清除选择
  const clearSelection = useCallback(() => {
    setSelectedIds([])
  }, [])

  // 是否全选
  const isAllSelected = data.length > 0 && selectedIds.length === data.length
  
  // 是否部分选择
  const isIndeterminate = selectedIds.length > 0 && selectedIds.length < data.length

  return {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    isAllSelected,
    isIndeterminate,
    selectedCount: selectedIds.length
  }
}