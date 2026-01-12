import { apiClient } from '@/modules/commons/lib/api/client'
import type { Page } from '@/modules/commons/types/api'
import type {
  BinanceAccount,
  BinanceAccountCreateDto,
  BinanceAccountUpdateDto,
  BinanceAccountQueryDto,
} from './binanceAccount.types'

/**
 * Binance账户表 API服务
 */
export const binanceAccountApi = {
  /**
   * 分页查询Binance账户表列表
   */
  getList: (params: BinanceAccountQueryDto) => 
    apiClient.get<Page<BinanceAccount>>('/api/binance/binanceAccount/page', { params }),
  
  /**
   * 根据ID查询Binance账户表详情
   */
  getById: (id: number) => 
    apiClient.get<BinanceAccount>(`/api/binance/binanceAccount/${id}`),
  
  /**
   * 创建Binance账户表
   */
  create: (data: BinanceAccountCreateDto) => 
    apiClient.post<BinanceAccount>('/api/binance/binanceAccount', data),
  
  /**
   * 更新Binance账户表
   */
  update: (data: BinanceAccountUpdateDto) => 
    apiClient.put<BinanceAccount>('/api/binance/binanceAccount', data),
  
  /**
   * 删除Binance账户表
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/binance/binanceAccount/${id}`),
  
  /**
   * 批量删除Binance账户表
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/binance/binanceAccount/batch', { data: ids }),

  /**
   * 导出Binance账户表数据
   */
  export: (params: BinanceAccountQueryDto) =>
    apiClient.get('/api/binance/binanceAccount/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入Binance账户表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/binance/binanceAccount/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}