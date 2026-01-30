import { useState, useCallback } from 'react'

/**
 * 强制刷新 Hook
 * 提供触发器和触发函数
 */
export function useForceRefresh() {
  const [trigger, setTrigger] = useState(0)
  
  const forceRefresh = useCallback(() => {
    setTrigger(prev => prev + 1)
  }, [])
  
  return {
    trigger,
    forceRefresh
  }
}