import { useState, useEffect, useMemo } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import type { SearchField } from '../components/SearchForm'

/**
 * URL 查询参数管理 Hook
 * 支持查询参数的持久化和同步
 */
export function useUrlSearchParams<T extends Record<string, unknown>>(
  defaultParams: T
): {
  params: T
  updateParams: (newParams: Partial<T>) => void
  resetParams: () => void
}

export function useUrlSearchParams(
  searchFields: SearchField[]
): {
  params: Record<string, unknown>
  updateParams: (newParams: Record<string, unknown>) => void
  resetParams: () => void
}

export function useUrlSearchParams(
  input: SearchField[] | Record<string, unknown>
): {
  params: Record<string, unknown>
  updateParams: (newParams: Record<string, unknown>) => void
  resetParams: () => void
} {
  const router = useRouter()
  const searchParams = useSearchParams()

  // 生成默认参数
  const defaultParams = Array.isArray(input)
    ? generateDefaultParamsFromFields(input)
    : input

  // 直接在初始化时读取URL参数
  const [params, setParams] = useState<Record<string, unknown>>(() => {
    const result: Record<string, unknown> = { ...defaultParams }

    // 从URL中读取参数并转换类型
    for (const key of Object.keys(defaultParams)) {
      const urlValue = searchParams.get(key)
      if (urlValue !== null) {
        const defaultValue = defaultParams[key]

        if (typeof defaultValue === 'number') {
          const numValue = Number(urlValue)
          if (!isNaN(numValue)) {
            result[key] = numValue
          }
        } else if (typeof defaultValue === 'boolean') {
          result[key] = urlValue === 'true'
        } else {
          result[key] = urlValue
        }
      }
    }

    return result
  })

  // 同步URL参数
  useEffect(() => {
    const urlParams = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        urlParams.set(key, String(value))
      }
    })

    const queryString = urlParams.toString()
    const newUrl = queryString
      ? `${window.location.pathname}?${queryString}`
      : window.location.pathname
    router.replace(newUrl)
  }, [params, router])

  // 稳定的 updateParams 函数引用
  const updateParams = useMemo(() => {
    return (newParams: Record<string, unknown>) => {
      setParams((currentParams) => {
        // 检查参数是否真的发生了变化
        const hasChanges = Object.keys(newParams).some(
          (key) => currentParams[key] !== newParams[key]
        )

        if (!hasChanges) {
          return currentParams // 没有变化，返回原对象避免重新渲染
        }

        // 如果是重置操作（只包含分页参数），则完全替换而不是合并
        const isReset =
          Object.keys(newParams).length <= 2 &&
          newParams.pageNum !== undefined &&
          newParams.pageSize !== undefined

        return isReset ? newParams : { ...currentParams, ...newParams }
      })
    }
  }, [])

  // 稳定的 resetParams 函数引用
  const resetParams = useMemo(() => {
    return () => {
      setParams((currentParams) => ({
        pageNum: 1,
        pageSize: currentParams.pageSize || 10,
      }))
    }
  }, [])

  return {
    params,
    updateParams,
    resetParams,
  }
}

/**
 * 从搜索字段生成默认参数
 */
function generateDefaultParamsFromFields(fields: SearchField[]) {
  const defaultParams: Record<string, unknown> = {
    pageNum: 1,
    pageSize: 10,
  }

  fields.forEach((field) => {
    switch (field.type) {
      case 'number':
        defaultParams[field.key] = undefined
        break
      case 'select':
        defaultParams[field.key] = undefined
        break
      default:
        defaultParams[field.key] = ''
        break
    }
  })

  return defaultParams
}
