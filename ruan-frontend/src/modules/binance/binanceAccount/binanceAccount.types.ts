import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * Binance账户表 实体类型
 */
export interface BinanceAccount extends BaseEntity {
  /** 账户名称 */
  accountName: string
  /** 绑定手机号 */
  mobile?: string
  /** 绑定邮箱 */
  email?: string
  /** Binance API Key */
  apiKey: string
  /** Binance Secret Key(加密存储) */
  secretKey: string
  /** 是否启用 */
  isActive: number
  /** 备注 */
  remark?: string
}

/**
 * Binance账户表 创建DTO
 */
export interface BinanceAccountCreateDto {
}

/**
 * Binance账户表 更新DTO
 */
export interface BinanceAccountUpdateDto extends BinanceAccountCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * Binance账户表 查询DTO
 */
export interface BinanceAccountQueryDto extends BaseQuery {
  /** 账户名称 */
  accountName?: string
}