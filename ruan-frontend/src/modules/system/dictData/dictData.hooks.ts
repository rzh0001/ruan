'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { dictDataApi } from './dictData.api'
import type { SysDictData, DictDataQueryDto, DictDataCreateDto, DictDataUpdateDto, SysDictDataTreeVO } from './dictData.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/modules/commons/utils/query-utils'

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
    onSuccess: () => {
      toast.success('创建字典数据成功')
      // 刷新所有相关的查询
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-tree'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-by-type'] })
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
    onSuccess: () => {
      toast.success('更新字典数据成功')
      // 刷新所有相关的查询
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-tree'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-by-type'] })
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
    onSuccess: () => {
      toast.success('删除字典数据成功')
      // 刷新所有相关的查询
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-tree'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-by-type'] })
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
      // 刷新所有相关的查询
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-tree'] })
      queryClient.invalidateQueries({ queryKey: ['dictData-by-type'] })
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
