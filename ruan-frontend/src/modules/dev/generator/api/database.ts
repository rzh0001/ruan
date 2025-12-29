import { apiClient } from '@/modules/commons/lib/api/client'
import type { TableInfo, TableStructure, ColumnInfo } from '../types'

/**
 * 数据库元数据API服务
 */
export const databaseApi = {
  /**
   * 获取数据库表列表
   */
  getTables: () => 
    apiClient.get<TableInfo[]>('/api/database/metadata/tables'),

  /**
   * 获取指定表的结构信息
   */
  getTableStructure: (tableName: string) => 
    apiClient.get<TableStructure>(`/api/database/metadata/tables/${tableName}/structure`),

  /**
   * 获取指定表的字段信息
   */
  getTableColumns: (tableName: string) => 
    apiClient.get<ColumnInfo[]>(`/api/database/metadata/tables/${tableName}/columns`),

  /**
   * 检查表是否存在
   */
  checkTableExists: (tableName: string) => 
    apiClient.get<boolean>(`/api/database/metadata/tables/${tableName}/exists`),
}