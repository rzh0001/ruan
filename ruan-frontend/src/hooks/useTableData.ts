import { useQuery } from '@tanstack/react-query'
import { useMemo, useState, useEffect } from 'react'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 通用的表格数据管理 Hook
 * 支持防抖、强制刷新触发器、稳定查询键等功能
 */
export function useTableData<TQueryParams extends Record<string, unknown>, TResponse>(
  queryKey: string,
  queryFn: (params: TQueryParams) => Promise<TResponse>,
  queryParams: TQueryParams,
  forceRefreshTrigger?: number,
  options?: {
    debounceMs?: number
    staleTime?: number
    gcTime?: number
  }
) {
  const { debounceMs = 300, ...queryOptions } = options || {}
  
  // 使用防抖来避免频繁的查询参数变化
  const [debouncedParams, setDebouncedParams] = useState(queryParams)
  
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedParams(queryParams)
    }, debounceMs)
    
    return () => clearTimeout(timer)
  }, [queryParams, debounceMs])
  
  // 创建稳定的查询键，包含强制刷新触发器
  const stableQueryKey = useMemo(() => {
    const filteredParams = Object.entries(debouncedParams)
      .filter(([, value]) => value !== undefined && value !== null && value !== '')
      .reduce((acc, [key, value]) => ({ ...acc, [key]: value }), {})
    
    // 包含 forceRefreshTrigger 确保即使参数相同也会重新请求
    return [queryKey, 'list', filteredParams, forceRefreshTrigger]
  }, [queryKey, debouncedParams, forceRefreshTrigger])

  return useQuery({
    queryKey: stableQueryKey,
    queryFn: () => queryFn(debouncedParams),
    ...defaultQueryConfig,
    ...queryOptions,
  })
}