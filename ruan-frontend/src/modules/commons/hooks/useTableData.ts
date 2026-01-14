'use client'

import { useState, useCallback, useEffect, useMemo, useRef } from 'react'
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
  
  // 使用ref来避免fetchData变化导致的重新渲染
  const fetchDataRef = useRef(fetchData)
  fetchDataRef.current = fetchData

  const loadData = useCallback(async () => {
    setLoading(true)
    setError(null)
    // 不清空数据，保持表格高度稳定
    
    try {
      const result = await fetchDataRef.current(params)
      setData(result.data.records || [])
      setTotal(result.data.totalRow || 0)
    } catch (err) {
      const error = err as Error
      setError(error)
      toast.error(`数据加载失败: ${error.message}`)
    } finally {
      setLoading(false)
    }
  }, [params])

  // 使用 useRef 来避免 loadData 的依赖问题
  const paramsRef = useRef(params)
  paramsRef.current = params

  const stableLoadData = useCallback(async () => {
    setLoading(true)
    setError(null)
    
    try {
      const result = await fetchDataRef.current(paramsRef.current)
      setData(result.data.records || [])
      setTotal(result.data.totalRow || 0)
    } catch (err) {
      const error = err as Error
      setError(error)
      toast.error(`数据加载失败: ${error.message}`)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    stableLoadData()
  }, [params, stableLoadData])

  const updateParams = useCallback((newParams: Partial<any>) => {
    setParams((prev: any) => ({ ...prev, ...newParams }))
    setSelectedIds([])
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

  // 稳定化返回的对象
  const result = useMemo(() => ({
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
    loadData: stableLoadData,
    updateParams,
    selectAll,
    selectOne,
    clearSelection,
  }), [
    data,
    total,
    loading,
    error,
    params,
    selectedIds,
    isAllSelected,
    stableLoadData,
    updateParams,
    selectAll,
    selectOne,
    clearSelection,
  ])

  return result
}