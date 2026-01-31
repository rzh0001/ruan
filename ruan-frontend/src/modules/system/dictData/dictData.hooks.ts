'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { dictDataApi } from './dictData.api'
import type { SysDictData, DictDataQueryDto, DictDataCreateDto, DictDataUpdateDto, SysDictDataTreeVO } from './dictData.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 字典数据表格数据管理 - 使用React Query
 */
export function useDictDataTableData(queryParams: DictDataQueryDto) {
  return useQuery({
    queryKey: ['dictDatas', queryParams],
    queryFn: () => dictDataApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}

/**
 * 获取字典数据树形结构
 */
export function useDictDataTree(dictCode?: string | null) {
  return useQuery({
    queryKey: dictCode ? ['dictData-tree', dictCode] : ['dictData-tree'],
    queryFn: () => dictCode ? dictDataApi.getTreeByDictCode(dictCode) : dictDataApi.getTree(),
    ...defaultQueryConfig,
    enabled: true, // 始终启用查询
  })
}

/**
 * 根据字典类型获取字典数据列表
 */
export function useDictDataByType(dictCode: string) {
  return useQuery({
    queryKey: ['dictData-by-type', dictCode],
    queryFn: () => dictDataApi.getListByDictCode(dictCode),
    ...defaultQueryConfig,
    enabled: !!dictCode, // 只有当dictCode存在时才启用查询
  })
}

/**
 * 创建字典数据
 */
export function useCreateDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictDataCreateDto) => dictDataApi.create(data),
    onSuccess: (result, variables) => {
      toast.success('创建字典数据成功')
      
      // 精细化缓存失效 - 只失效相关的缓存
      const dictCode = variables.dictCode
      
      // 失效特定字典类型的缓存
      queryClient.invalidateQueries({ 
        queryKey: ['dictData', dictCode] 
      })
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-by-type', dictCode] 
      })
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-tree', dictCode] 
      })
      
      // 失效包含该字典的批量查询缓存
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-multiple'],
        predicate: (query) => {
          const queryKey = query.queryKey as string[]
          return queryKey.length > 2 && Array.isArray(queryKey[1]) && queryKey[1].includes(dictCode)
        }
      })
      
      // 失效分页查询（如果有dictCode过滤）
      queryClient.invalidateQueries({ 
        queryKey: ['dictDatas'],
        predicate: (query) => {
          const queryKey = query.queryKey as any[]
          return queryKey.length > 1 && queryKey[1]?.dictCode === dictCode
        }
      })
      
      // 失效全量树形结构（如果没有指定dictCode）
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-tree'],
        exact: true // 只失效完全匹配的查询
      })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建字典数据失败')
    },
  })
}

/**
 * 更新字典数据
 */
export function useUpdateDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictDataUpdateDto) => dictDataApi.update(data),
    onSuccess: (result, variables) => {
      toast.success('更新字典数据成功')
      
      // 精细化缓存失效
      const dictCode = variables.dictCode
      
      // 失效特定字典类型的缓存
      queryClient.invalidateQueries({ 
        queryKey: ['dictData', dictCode] 
      })
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-by-type', dictCode] 
      })
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-tree', dictCode] 
      })
      
      // 失效包含该字典的批量查询缓存
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-multiple'],
        predicate: (query) => {
          const queryKey = query.queryKey as string[]
          return queryKey.length > 2 && Array.isArray(queryKey[1]) && queryKey[1].includes(dictCode)
        }
      })
      
      // 失效分页查询
      queryClient.invalidateQueries({ 
        queryKey: ['dictDatas'],
        predicate: (query) => {
          const queryKey = query.queryKey as any[]
          return queryKey.length > 1 && queryKey[1]?.dictCode === dictCode
        }
      })
      
      // 失效全量树形结构
      queryClient.invalidateQueries({ 
        queryKey: ['dictData-tree'],
        exact: true
      })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新字典数据失败')
    },
  })
}

/**
 * 删除字典数据
 */
export function useDeleteDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => dictDataApi.delete(id),
    onSuccess: (result, deletedId) => {
      toast.success('删除字典数据成功')
      
      // 删除操作失效所有字典数据相关的缓存
      // 用户刷新页面时会重新加载全局字典数据
      queryClient.invalidateQueries({ queryKey: ['dictData'] })
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-by-type'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-tree'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-multiple'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除字典数据失败')
    },
  })
}

/**
 * 批量删除字典数据
 */
export function useBatchDeleteDictDatas() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => dictDataApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个字典数据`)
      
      // 批量删除失效所有相关缓存
      // 用户刷新页面时会重新加载全局字典数据
      queryClient.invalidateQueries({ queryKey: ['dictData'] })
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-by-type'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-tree'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-multiple'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入字典数据
 */
export function useImportDictDatas() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => dictDataApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
