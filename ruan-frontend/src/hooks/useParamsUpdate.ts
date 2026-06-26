import { useCallback } from 'react'

/**
 * 参数更新 Hook
 * 封装参数更新逻辑，支持控制是否强制刷新
 */
export function useParamsUpdate(
  updateParams: (params: Record<string, unknown>) => void,
  forceRefresh: () => void
) {
  // 用户主动操作的参数更新（触发强制刷新）
  const handleParamsUpdate = useCallback((newParams: Record<string, unknown>, shouldForceRefresh = true) => {
    updateParams(newParams)
    if (shouldForceRefresh) {
      forceRefresh()
    }
  }, [updateParams, forceRefresh])

  // 系统自动操作的参数更新（不触发强制刷新）
  const handleSystemParamsUpdate = useCallback((newParams: Record<string, unknown>) => {
    updateParams(newParams)
  }, [updateParams])
  
  return {
    handleParamsUpdate,
    handleSystemParamsUpdate
  }
}