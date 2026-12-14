import { useCallback } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { sysDictDataApi } from '@/modules/system/sysDictData/sysDictData.data'
import type { SysDictDataSimple } from '@/modules/system/sysDictData/sysDictData.data'

/** 字典数据的有效期：5 分钟内视为新鲜；到期后由 react-query 触发一次轻量重读。 */
const DICT_STALE_TIME = 5 * 60 * 1000
/** 字典数据缓存回收时间：10 分钟。有限值确保字典更新能最终反映到界面。 */
const DICT_GC_TIME = 10 * 60 * 1000

// 全局字典数据存储（一次拉取、全应用共享）
let globalDictStore: Record<string, SysDictDataSimple[]> = {}
let isGlobalDictLoaded = false
let globalDictPromise: Promise<void> | null = null

/** 字典缓存代数。刷新时递增，使所有依赖字典的 queryKey 变化、触发重新读取。 */
let globalDictVersion = 0

/**
 * 初始化全局字典数据
 * 页面加载时一次性获取所有字典数据
 */
async function initGlobalDictData(): Promise<void> {
  if (isGlobalDictLoaded || globalDictPromise) {
    return globalDictPromise || Promise.resolve()
  }

  globalDictPromise = (async () => {
    try {
      // 获取所有字典数据（后端已按字典编码归类）
      const response = await sysDictDataApi.getAllDictData()
      globalDictStore = response.data

      // 对每个字典的数据进行排序
      Object.keys(globalDictStore).forEach(dictCode => {
        globalDictStore[dictCode] = globalDictStore[dictCode].sort(
          (a, b) => (a.sortOrder || 0) - (b.sortOrder || 0)
        )
      })

      isGlobalDictLoaded = true
    } catch (error) {
      console.error('❌ 全局字典数据加载失败:', error)
      // 失败也标记为已加载，避免重复风暴；下次刷新可重新拉取
      isGlobalDictLoaded = true
    }
  })()

  return globalDictPromise
}

/**
 * 字典数据Hook
 * 从全局存储中获取字典数据，如果未加载则先初始化。
 * queryKey 带缓存代数，字典刷新后会自动重新读取。
 */
export function useDictData(dictCode: string) {
  return useQuery({
    queryKey: ['dictData', dictCode, globalDictVersion],
    queryFn: async () => {
      if (!dictCode) {
        return []
      }

      await initGlobalDictData()
      return globalDictStore[dictCode] || []
    },
    enabled: !!dictCode,
    staleTime: DICT_STALE_TIME,
    gcTime: DICT_GC_TIME,
  })
}

/**
 * 字典数据映射Hook
 * 提供字典值到标签的映射功能
 */
export function useDictDataMap(dictCode: string) {
  const { data, isLoading, error } = useDictData(dictCode)

  const valueToLabelMap = new Map<string, string>()
  const labelToValueMap = new Map<string, string>()

  if (data) {
    data.forEach(item => {
      valueToLabelMap.set(item.dictValue, item.dictLabel)
      labelToValueMap.set(item.dictLabel, item.dictValue)
    })
  }

  const getLabel = (value: string | number | undefined | null): string => {
    if (value === undefined || value === null || value === '') {
      return '-'
    }
    return valueToLabelMap.get(String(value)) || String(value)
  }

  /** 获取字典值的 tagColor（用于统一标签配色）。 */
  const getTagColor = (value: string | number | undefined | null): string | undefined => {
    if (value === undefined || value === null || value === '') return undefined
    return data?.find(item => item.dictValue === String(value))?.tagColor
  }

  const getValue = (label: string): string | undefined => {
    return labelToValueMap.get(label)
  }

  const getOptions = () => {
    return data?.map(item => ({
      label: item.dictLabel,
      value: item.dictValue,
      data: item
    })) || []
  }

  return {
    data,
    loading: isLoading,
    error,
    getLabel,
    getTagColor,
    getValue,
    getOptions,
    valueToLabelMap,
    labelToValueMap
  }
}

/**
 * 字典标签显示Hook
 * 用于在表格或列表中显示字典标签
 */
export function useDictLabel(dictCode: string, value: string | number | undefined | null) {
  const { getLabel, loading } = useDictDataMap(dictCode)

  if (loading) {
    return '加载中...'
  }

  return getLabel(value)
}

/**
 * 获取全局字典存储状态
 */
export function getGlobalDictStatus() {
  return {
    isLoaded: isGlobalDictLoaded,
    dictCount: Object.keys(globalDictStore).length,
    dictCodes: Object.keys(globalDictStore),
    version: globalDictVersion,
  }
}

/**
 * 刷新全局字典数据（底层：重置模块级存储并重新拉取）。
 * 普通调用方请使用 useRefreshDictData，以同时失效 react-query 缓存。
 */
export function refreshGlobalDictData(): Promise<void> {
  globalDictStore = {}
  isGlobalDictLoaded = false
  globalDictPromise = null
  globalDictVersion += 1
  return initGlobalDictData()
}

/**
 * 字典刷新 Hook：管理员在字典管理页保存后调用，
 * 同时重置模块级全局字典存储与 react-query 缓存，保证所有消费方立即更新。
 */
export function useRefreshDictData() {
  const queryClient = useQueryClient()
  return useCallback(async () => {
    await refreshGlobalDictData()
    await queryClient.invalidateQueries({ queryKey: ['dictData'] })
  }, [queryClient])
}
