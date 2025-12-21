import { useState, useEffect, useCallback } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'

/**
 * URL 查询参数管理 Hook
 * 支持查询参数的持久化和同步
 */
export function useUrlSearchParams<T extends Record<string, any>>(
  defaultParams: T
) {
  const router = useRouter()
  const searchParams = useSearchParams()
  
  // 初始化参数状态
  const [params, setParams] = useState<T>(() => {
    const result = { ...defaultParams } as T
    
    // 从 URL 中读取参数
    Object.keys(defaultParams).forEach(key => {
      const defaultValue = defaultParams[key]
      
      // 处理数组类型参数
      if (Array.isArray(defaultValue)) {
        const values = searchParams.getAll(key)
        if (values.length > 0) {
          // 根据默认值的类型转换数组元素
          if (defaultValue.length > 0) {
            const firstDefault = defaultValue[0]
            if (typeof firstDefault === 'number') {
              (result as any)[key] = values.map(v => Number(v)).filter(v => !isNaN(v))
            } else if (typeof firstDefault === 'boolean') {
              (result as any)[key] = values.map(v => v === 'true')
            } else {
              (result as any)[key] = values
            }
          } else {
            (result as any)[key] = values
          }
        }
      } else {
        // 处理单值参数
        const value = searchParams.get(key)
        if (value !== null) {
          // 尝试转换类型
          if (typeof defaultValue === 'number') {
            const numValue = Number(value)
            if (!isNaN(numValue)) {
              (result as any)[key] = numValue
            }
          } else if (typeof defaultValue === 'boolean') {
            (result as any)[key] = value === 'true'
          } else {
            (result as any)[key] = value
          }
        }
      }
    })
    
    return result
  })

  // 更新参数并同步到 URL
  const updateParams = useCallback((newParams: Partial<T>) => {
    const updatedParams = { ...params, ...newParams }
    setParams(updatedParams)
    
    // 构建新的 URL 参数
    const urlParams = new URLSearchParams()
    Object.entries(updatedParams).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        // 对于数组类型，需要特殊处理
        if (Array.isArray(value)) {
          value.forEach(item => urlParams.append(key, String(item)))
        } else {
          urlParams.set(key, String(value))
        }
      }
    })
    
    // 更新 URL
    const newUrl = `${window.location.pathname}?${urlParams.toString()}`
    router.replace(newUrl)
  }, [params, router])

  // 重置参数
  const resetParams = useCallback(() => {
    setParams(defaultParams)
    router.replace(window.location.pathname)
  }, [defaultParams, router])

  return {
    params,
    updateParams,
    resetParams,
  }
}