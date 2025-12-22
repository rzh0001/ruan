'use client'

import { useState, useCallback, useEffect } from 'react'
import { toast } from 'sonner'

/**
 * 通用表格数据管理 Hook
 * 
 * 只抽象最常用的逻辑：
 * - 数据查询状态
 * - 分页管理
 * - 选中状态
 * - 加载状态
 */
export function useTableData<T extends { id: number }>(
  fetchData: (params: any) => Promise<{ data: { records: T[], totalRow: number } }>,
  defaultParams: any = {}
) {
  const [data, setData] = useState<T[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)
  const [params, setParams] = useState(defaultParams)
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  const loadData = useCallback(async () => {
    setLoading(true)
    setError(null)
    
    try {
      const result = await fetchData(params)
      setData(result.data.records || [])
      setTotal(result.data.totalRow || 0)
    } catch (err) {
      const error = err as Error
      setError(error)
      toast.error(`数据加载失败: ${error.message}`)
    } finally {
      setLoading(false)
    }
  }, [fetchData, params])

  useEffect(() => {
    loadData()
  }, [loadData])

  const updateParams = useCallback((newParams: Partial<any>) => {
    setParams((prev: any) => ({ ...prev, ...newParams }))
  }, [])

  const selectAll = useCallback((checked: boolean) => {
    setSelectedIds(checked ? data.map(item => item.id) : [])
  }, [data])

  const selectOne = useCallback((id: number, checked: boolean) => {
    setSelectedIds(prev => 
      checked ? [...prev, id] : prev.filter(selectedId => selectedId !== id)
    )
  }, [])

  const clearSelection = useCallback(() => {
    setSelectedIds([])
  }, [])

  return {
    // 数据状态
    data,
    total,
    loading,
    error,
    params,
    
    // 选中状态
    selectedIds,
    isAllSelected: data.length > 0 && selectedIds.length === data.length,
    
    // 操作方法
    loadData,
    updateParams,
    selectAll,
    selectOne,
    clearSelection,
  }
}