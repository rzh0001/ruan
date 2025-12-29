import { useQuery } from '@tanstack/react-query'
import { databaseApi } from '../api'

/**
 * 获取数据库表列表
 */
export function useTables() {
  return useQuery({
    queryKey: ['database', 'tables'],
    queryFn: databaseApi.getTables,
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
  })
}

/**
 * 获取表结构信息
 */
export function useTableStructure(tableName: string, enabled = true) {
  return useQuery({
    queryKey: ['database', 'table-structure', tableName],
    queryFn: () => databaseApi.getTableStructure(tableName),
    enabled: enabled && !!tableName,
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
  })
}

/**
 * 获取表字段信息
 */
export function useTableColumns(tableName: string, enabled = true) {
  return useQuery({
    queryKey: ['database', 'table-columns', tableName],
    queryFn: () => databaseApi.getTableColumns(tableName),
    enabled: enabled && !!tableName,
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
  })
}

/**
 * 检查表是否存在
 */
export function useTableExists(tableName: string, enabled = true) {
  return useQuery({
    queryKey: ['database', 'table-exists', tableName],
    queryFn: () => databaseApi.checkTableExists(tableName),
    enabled: enabled && !!tableName,
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
  })
}