'use client'

import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { binanceAccountApi } from './binanceAccount.api'
import type { BinanceAccount, BinanceAccountQueryDto, BinanceAccountCreateDto, BinanceAccountUpdateDto } from './binanceAccount.types'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/modules/commons/utils/query-utils'

/**
 * Binance账户表列表数据管理 - 使用React Query
 */
export function useBinanceAccountTableData(queryParams: BinanceAccountQueryDto) {
  return useQuery({
    queryKey: ['binanceAccount', queryParams],
    queryFn: () => binanceAccountApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}


/**
 * 获取单个Binance账户表详情
 */
export function useGetBinanceAccount(id: number, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['binanceAccount', id],
    queryFn: () => binanceAccountApi.getById(id),
    enabled: options?.enabled !== false && id > 0,
    ...defaultQueryConfig,
  })
}

/**
 * 创建Binance账户表
 */
export function useCreateBinanceAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: BinanceAccountCreateDto) => binanceAccountApi.create(data),
    onSuccess: () => {
      toast.success('创建Binance账户表成功')
      queryClient.invalidateQueries({ queryKey: ['binanceAccount'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建Binance账户表失败')
    },
  })
}

/**
 * 更新Binance账户表
 */
export function useUpdateBinanceAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: BinanceAccountUpdateDto) => binanceAccountApi.update(data),
    onSuccess: () => {
      toast.success('更新Binance账户表成功')
      queryClient.invalidateQueries({ queryKey: ['binanceAccount'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新Binance账户表失败')
    },
  })
}

/**
 * 删除Binance账户表
 */
export function useDeleteBinanceAccount() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => binanceAccountApi.delete(id),
    onSuccess: () => {
      toast.success('删除Binance账户表成功')
      queryClient.invalidateQueries({ queryKey: ['binanceAccount'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除Binance账户表失败')
    },
  })
}

/**
 * 批量删除Binance账户表
 */
export function useBatchDeleteBinanceAccounts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => binanceAccountApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个Binance账户表`)
      queryClient.invalidateQueries({ queryKey: ['binanceAccount'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入Binance账户表
 */
export function useImportBinanceAccounts() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => binanceAccountApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['binanceAccount'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}