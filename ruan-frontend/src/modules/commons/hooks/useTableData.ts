'use client'

import { useState, useCallback, useEffect, useMemo } from 'react'
import { toast } from 'sonner'

/**
 * 通用表格数据管理 Hook
 * 
 * 简化逻辑：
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

  // 稳定的数据加载函数
  const loadData = useCallback(async (queryParams: any) => {
    setLoading(true)
    setError(null)
    
    try {
      const result = await fetchData(queryParams)
      setData(result.data.records || [])
      setTotal(result.data.totalRow || 0)
    } catch (err) {
      const error = err as Error
      setError(error)
      toast.error(`数据加载失败: ${error.message}`)
      // 发生错误时不清空现有数据，保持用户体验
    } finally {
      setLoading(false)
    }
  }, [fetchData])

  // 当参数变化时加载数据
  useEffect(() => {
    loadData(params)
  }, [params, loadData])

  const updateParams = useCallback((newParams: Partial<any>) => {
    setParams((prev: any) => ({ ...prev, ...newParams }))
    setSelectedIds([]) // 参数变化时清空选择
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

  const isAllSelected = useMemo(() => {
    return data.length > 0 && selectedIds.length === data.length
  }, [data.length, selectedIds.length])

  // 手动刷新数据
  const refresh = useCallback(() => {
    loadData(params)
  }, [loadData, params])

  return {
    // 数据状态
    data,
    total,
    loading,
    error,
    params,
    
    // 选中状态
    selectedIds,
    isAllSelected,
    
    // 操作方法
    loadData: refresh,
    updateParams,
    selectAll,
    selectOne,
    clearSelection,
    setSelectedIds, // 添加这个方法
  }
}