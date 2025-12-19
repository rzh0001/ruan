import { useState, useCallback } from 'react'

/**
 * 无缓存查询Hook
 * 每次调用都发送新的请求，不依赖任何缓存机制
 */
export function useQuery<T, P = any>(
  queryFn: (params?: P) => Promise<T>,
  initialParams?: P
) {
  const [data, setData] = useState<T | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const execute = useCallback(async (params?: P) => {
    setIsLoading(true)
    // 只在有错误时才清空错误状态，避免不必要的重渲染
    if (error) {
      setError(null)
    }
    
    try {
      const result = await queryFn(params)
      // 只有在成功获取数据后才更新data，避免闪烁
      setData(result)
      return result
    } catch (err) {
      const error = err as Error
      setError(error)
      // 查询失败时不清空现有数据，保持界面稳定
      throw error
    } finally {
      setIsLoading(false)
    }
  }, [queryFn, error])

  // 不自动执行，由组件手动控制

  return {
    data,
    isLoading,
    error,
    execute,
  }
}

/**
 * 无缓存变更Hook
 */
export function useMutation<T, P = any>(
  mutationFn: (params: P) => Promise<T>
) {
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<Error | null>(null)

  const mutate = useCallback(async (params: P) => {
    setIsLoading(true)
    setError(null)
    
    try {
      const result = await mutationFn(params)
      return result
    } catch (err) {
      const error = err as Error
      setError(error)
      throw error
    } finally {
      setIsLoading(false)
    }
  }, [mutationFn])

  return {
    mutate,
    isLoading,
    error,
  }
}