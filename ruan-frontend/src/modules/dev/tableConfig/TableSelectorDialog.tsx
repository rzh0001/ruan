'use client'

import { useState, useMemo } from 'react'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Search, Database } from 'lucide-react'
import { DataTable } from '@/modules/commons/components/DataTable'
import { useAvailableTables } from './tableConfig.hooks'
import type { TableInfo } from './tableConfig.types'
import type { TableColumn } from '@/modules/commons/components/DataTable'

interface TableSelectorDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  onTableSelect: (tableName: string) => void
  loading?: boolean // 添加loading状态
}

export function TableSelectorDialog({
  open,
  onOpenChange,
  onTableSelect,
  loading = false
}: TableSelectorDialogProps) {
  const { availableTables, loading: tablesLoading } = useAvailableTables()
  const [searchTerm, setSearchTerm] = useState('')
  const [filterType, setFilterType] = useState<'all' | 'business' | 'system' | 'dev' | 'unconfigured'>('all')

  // 过滤和搜索表
  const filteredTables = useMemo(() => {
    let filtered = availableTables

    // 按类型过滤
    if (filterType === 'business') {
      filtered = filtered.filter(table => 
        !table.tableName.toLowerCase().startsWith('dev_') &&
        !table.tableName.toLowerCase().startsWith('sys_')
      )
    } else if (filterType === 'system') {
      filtered = filtered.filter(table => 
        table.tableName.toLowerCase().startsWith('sys_')
      )
    } else if (filterType === 'dev') {
      filtered = filtered.filter(table => 
        table.tableName.toLowerCase().startsWith('dev_')
      )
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
  }, [availableTables, searchTerm, filterType])

  // 统计不同类型的表数量
  const tableStats = useMemo(() => {
    const businessTables = availableTables.filter(table => 
      !table.tableName.toLowerCase().startsWith('sys_') &&
      !table.tableName.toLowerCase().startsWith('dev_')
    )
    const systemTables = availableTables.filter(table => 
      table.tableName.toLowerCase().startsWith('sys_')
    )
    const devTables = availableTables.filter(table => 
      table.tableName.toLowerCase().startsWith('dev_')
    )

    return {
      all: availableTables.length,
      business: businessTables.length,
      system: systemTables.length,
      dev: devTables.length,
    }
  }, [availableTables])

  const handleTableClick = (table: TableInfo) => {
    console.log('表被选择:', table.tableName)
    onTableSelect(table.tableName)
    onOpenChange(false)
    setSearchTerm('')
    setFilterType('all')
  }

  const getTableTypeColor = (tableName: string) => {
    const name = tableName.toLowerCase()
    if (name.startsWith('sys_')) return 'bg-red-100 text-red-800'
    if (name.startsWith('dev_')) return 'bg-green-100 text-green-800'
    return 'bg-blue-100 text-blue-800'
  }

  const getTableTypeLabel = (tableName: string) => {
    const name = tableName.toLowerCase()
    if (name.startsWith('sys_')) return '系统表'
    if (name.startsWith('dev_')) return '开发表'
    return '业务表'
  }

  const columns: TableColumn[] = [
    { key: 'tableName', label: '表名', visible: true },
    { key: 'tableComment', label: '表注释', visible: true },
    { key: 'tableType', label: '表类型', visible: true },
    { key: 'schemaName', label: '数据库', visible: true },
  ]

  const renderCell = (item: TableInfo, columnKey: string) => {
    switch (columnKey) {
      case 'tableName':
        return (
          <div className="flex items-center gap-2">
            <code className="text-sm font-mono bg-gray-100 px-2 py-1 rounded">
              {item.tableName}
            </code>
            <Badge
              variant="secondary"
              className={getTableTypeColor(item.tableName)}
            >
              {getTableTypeLabel(item.tableName)}
            </Badge>
          </div>
        )
      case 'tableComment':
        return <div className="text-gray-600">{item.tableComment || '-'}</div>
      case 'tableType':
        return item.tableType
      case 'schemaName':
        return item.schemaName
      default:
        return null
    }
  }

  const renderActions = (item: TableInfo) => (
    <Button
      variant="ghost"
      size="sm"
      onClick={() => handleTableClick(item)}
      disabled={loading}
    >
      {loading ? '生成中...' : '选择'}
    </Button>
  )

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-6xl max-h-[90vh]">
        <DialogHeader>
          <DialogTitle className="flex items-center">
            <Database className="mr-2 h-5 w-5" />
            选择数据表
          </DialogTitle>
          <DialogDescription>
            选择需要生成代码的数据表，系统将自动生成推荐的表配置和字段配置
          </DialogDescription>
        </DialogHeader>

        <div className="space-y-4">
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
              全部 ({tableStats.all})
            </Button>
            <Button
              variant={filterType === 'business' ? 'default' : 'outline'}
              size="sm"
              onClick={() => setFilterType('business')}
            >
              业务表 ({tableStats.business})
            </Button>
            <Button
              variant={filterType === 'system' ? 'default' : 'outline'}
              size="sm"
              onClick={() => setFilterType('system')}
            >
              系统表 ({tableStats.system})
            </Button>
            <Button
              variant={filterType === 'dev' ? 'default' : 'outline'}
              size="sm"
              onClick={() => setFilterType('dev')}
            >
              开发表 ({tableStats.dev})
            </Button>
          </div>

          {/* 表格 */}
          <div className="border rounded-lg">
            <DataTable
              columns={columns}
              data={filteredTables}
              loading={tablesLoading}
              getRowId={(item: TableInfo) => filteredTables.indexOf(item)}
              renderCell={renderCell}
              renderActions={renderActions}
              showSelection={false}
              emptyText="没有找到匹配的表"
            />
          </div>

          {/* 底部统计信息 */}
          {filteredTables.length > 0 && (
            <div className="text-sm text-gray-500 text-center pt-2 border-t">
              显示 {filteredTables.length} 个表，点击选择按钮将自动生成默认配置
            </div>
          )}
        </div>
      </DialogContent>
    </Dialog>
  )
}