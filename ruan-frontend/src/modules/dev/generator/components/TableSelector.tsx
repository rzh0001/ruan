'use client'

import React, { useState, useMemo } from 'react'
import { Search, Database, Table, RefreshCw } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { ScrollArea } from '@/components/ui/scroll-area'
import { Loading } from '@/modules/commons/components/Loading'
import type { TableInfo } from '../types'

interface TableSelectorProps {
  /** 表列表数据 */
  tables: TableInfo[]
  /** 当前选中的表名 */
  selectedTable?: string
  /** 表选择回调 */
  onTableSelect: (tableName: string) => void
  /** 加载状态 */
  loading?: boolean
  /** 刷新回调 */
  onRefresh?: () => void
}

/**
 * 表选择组件
 * 提供数据库表的选择功能，支持搜索和过滤
 */
export function TableSelector({
  tables,
  selectedTable,
  onTableSelect,
  loading = false,
  onRefresh
}: TableSelectorProps) {
  const [searchTerm, setSearchTerm] = useState('')
  const [filterType, setFilterType] = useState<'all' | 'sys' | 'dev' | 'other'>('all')

  // 过滤和搜索表
  const filteredTables = useMemo(() => {
    let filtered = tables

    // 按类型过滤
    if (filterType !== 'all') {
      filtered = filtered.filter(table => {
        const tableName = table.tableName.toLowerCase()
        switch (filterType) {
          case 'sys':
            return tableName.startsWith('sys_')
          case 'dev':
            return tableName.startsWith('dev_')
          case 'other':
            return !tableName.startsWith('sys_') && !tableName.startsWith('dev_')
          default:
            return true
        }
      })
    }

    // 按搜索词过滤
    if (searchTerm) {
      const term = searchTerm.toLowerCase()
      filtered = filtered.filter(table =>
        table.tableName.toLowerCase().includes(term) ||
        (table.tableComment && table.tableComment.toLowerCase().includes(term))
      )
    }

    return filtered
  }, [tables, searchTerm, filterType])

  // 统计不同类型的表数量
  const tableStats = useMemo(() => {
    const stats = {
      total: tables.length,
      sys: 0,
      dev: 0,
      other: 0
    }

    tables.forEach(table => {
      const tableName = table.tableName.toLowerCase()
      if (tableName.startsWith('sys_')) {
        stats.sys++
      } else if (tableName.startsWith('dev_')) {
        stats.dev++
      } else {
        stats.other++
      }
    })

    return stats
  }, [tables])

  const handleTableClick = (tableName: string) => {
    onTableSelect(tableName)
  }

  const getTableTypeColor = (tableName: string) => {
    const name = tableName.toLowerCase()
    if (name.startsWith('sys_')) return 'bg-blue-100 text-blue-800'
    if (name.startsWith('dev_')) return 'bg-green-100 text-green-800'
    return 'bg-gray-100 text-gray-800'
  }

  const getTableTypeLabel = (tableName: string) => {
    const name = tableName.toLowerCase()
    if (name.startsWith('sys_')) return '系统表'
    if (name.startsWith('dev_')) return '开发表'
    return '业务表'
  }

  if (loading) {
    return (
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center">
            <Database className="mr-2 h-5 w-5" />
            数据库表
          </CardTitle>
        </CardHeader>
        <CardContent>
          <Loading />
        </CardContent>
      </Card>
    )
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center justify-between">
          <div className="flex items-center">
            <Database className="mr-2 h-5 w-5" />
            数据库表
          </div>
          {onRefresh && (
            <Button
              variant="outline"
              size="sm"
              onClick={onRefresh}
              disabled={loading}
            >
              <RefreshCw className="h-4 w-4" />
            </Button>
          )}
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        {/* 搜索框 */}
        <div className="relative">
          <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
          <Input
            placeholder="搜索表名或注释..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="pl-10"
          />
        </div>

        {/* 类型过滤器 */}
        <div className="flex flex-wrap gap-2">
          <Button
            variant={filterType === 'all' ? 'default' : 'outline'}
            size="sm"
            onClick={() => setFilterType('all')}
          >
            全部 ({tableStats.total})
          </Button>
          <Button
            variant={filterType === 'sys' ? 'default' : 'outline'}
            size="sm"
            onClick={() => setFilterType('sys')}
          >
            系统表 ({tableStats.sys})
          </Button>
          <Button
            variant={filterType === 'dev' ? 'default' : 'outline'}
            size="sm"
            onClick={() => setFilterType('dev')}
          >
            开发表 ({tableStats.dev})
          </Button>
          <Button
            variant={filterType === 'other' ? 'default' : 'outline'}
            size="sm"
            onClick={() => setFilterType('other')}
          >
            业务表 ({tableStats.other})
          </Button>
        </div>

        {/* 表列表 */}
        <ScrollArea className="h-[400px]">
          <div className="space-y-2">
            {filteredTables.length === 0 ? (
              <div className="text-center py-8 text-gray-500">
                <Table className="mx-auto h-12 w-12 mb-2 opacity-50" />
                <p>没有找到匹配的表</p>
              </div>
            ) : (
              filteredTables.map((table) => (
                <div
                  key={table.tableName}
                  className={`
                    p-3 rounded-lg border cursor-pointer transition-all
                    ${selectedTable === table.tableName
                      ? 'border-blue-500 bg-blue-50 shadow-sm'
                      : 'border-gray-200 hover:border-gray-300 hover:bg-gray-50'
                    }
                  `}
                  onClick={() => handleTableClick(table.tableName)}
                >
                  <div className="flex items-start justify-between">
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 mb-1">
                        <code className="text-sm font-mono bg-gray-100 px-2 py-1 rounded">
                          {table.tableName}
                        </code>
                        <Badge
                          variant="secondary"
                          className={getTableTypeColor(table.tableName)}
                        >
                          {getTableTypeLabel(table.tableName)}
                        </Badge>
                      </div>
                      {table.tableComment && (
                        <p className="text-sm text-gray-600 truncate">
                          {table.tableComment}
                        </p>
                      )}
                      <div className="flex items-center gap-4 mt-2 text-xs text-gray-500">
                        <span>类型: {table.tableType}</span>
                        <span>数据库: {table.schemaName}</span>
                      </div>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        </ScrollArea>

        {/* 底部统计信息 */}
        {filteredTables.length > 0 && (
          <div className="text-sm text-gray-500 text-center pt-2 border-t">
            显示 {filteredTables.length} / {tables.length} 个表
          </div>
        )}
      </CardContent>
    </Card>
  )
}