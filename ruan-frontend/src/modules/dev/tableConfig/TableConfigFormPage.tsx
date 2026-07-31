'use client'

import { useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { Plus } from 'lucide-react'
import { TableConfigForm } from './TableConfigForm'
import { ColumnConfigSimpleList } from './ColumnConfigSimpleList'
import { useCreateTableConfig } from './tableConfig.hooks'
import { useTabsStore } from '@/stores/tabs'
import { toast } from 'sonner'
import type { TableConfigCreateDto } from './tableConfig.types'
import type { DevColumnConfig } from './tableConfig.types'

export function TableConfigFormPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const tableName = searchParams.get('tableName')
  const { removeTab } = useTabsStore()
  
  const [tableConfigId, setTableConfigId] = useState<number | null>(null)
  
  const createMutation = useCreateTableConfig()

  // 如果没有表名参数，返回错误页面
  if (!tableName) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-foreground mb-2">参数错误</h2>
          <p className="text-muted-foreground mb-4">缺少表名参数</p>
          <Button onClick={() => router.push('/dev/tableConfig')}>
            返回表配置管理
          </Button>
        </div>
      </div>
    )
  }

  // 处理表单提交
  const handleFormSubmit = async (data: TableConfigCreateDto) => {
    try {
      const result = await createMutation.mutateAsync(data)
      toast.success('表配置创建成功')
      
      // 保存表配置ID，用于字段配置
      if (result && typeof result === 'object' && 'data' in result) {
        const resData = (result as { data: unknown }).data
        if (resData && typeof resData === 'object' && 'id' in resData) {
          setTableConfigId((resData as { id: number }).id)
        }
      }
    } catch {
      // 错误已在hooks中处理
    }
  }

  // 处理取消操作
  const handleCancel = () => {
    const tabId = `table-config-new-${tableName}`
    removeTab(tabId)
    router.push('/dev/tableConfig')
  }

  // 处理字段配置的编辑和删除（暂时使用toast提示）
  const handleColumnEdit = (columnConfig: DevColumnConfig) => {
    toast.info(`编辑字段配置：${columnConfig.columnName}`)
  }

  const handleColumnDelete = (columnConfig: DevColumnConfig) => {
    toast.info(`删除字段配置：${columnConfig.columnName}`)
  }

  const handleColumnAdd = () => {
    if (!tableConfigId) {
      toast.warning('请先保存表配置')
      return
    }
    toast.info('新增字段配置')
  }

  return (
    <div className="h-full flex flex-col">

      {/* 主要内容区域 - 上下分布 */}
      <div className="flex-1 overflow-hidden flex flex-col">
        {/* 上半部分：表配置表单 */}
        <div className="shrink-0 border-b bg-card">
          <div className="p-1">
            <TableConfigForm
              initialData={undefined}
              onSubmit={handleFormSubmit}
              onCancel={handleCancel}
              loading={createMutation.isPending}
              defaultTableName={tableName}
            />
          </div>
        </div>

        {/* 下半部分：字段配置列表 */}
        <div className="flex-1 overflow-hidden flex flex-col bg-muted/50">
          <div className="p-1 pb-4 bg-card border-b">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-lg font-semibold text-foreground flex items-center gap-2">
                  <div className="w-1 h-6 bg-green-500 rounded"></div>
                  字段配置列表
                </h2>
              </div>
              
              {tableConfigId && (
                <Button
                  onClick={handleColumnAdd}
                  className="flex items-center gap-2"
                >
                  <Plus className="h-4 w-4" />
                  新增字段配置
                </Button>
              )}
            </div>
          </div>
          
          <div className="flex-1 overflow-hidden">
            {tableConfigId ? (
              <ColumnConfigSimpleList
                tableConfigId={tableConfigId}
                onEdit={handleColumnEdit}
                onDelete={handleColumnDelete}
                onAdd={handleColumnAdd}
              />
            ) : (
              <div className="h-full flex items-center justify-center bg-muted/50">
                <div className="text-center">
                  <div className="w-16 h-16 bg-gray-200 rounded-full flex items-center justify-center mx-auto mb-4">
                    <Plus className="h-8 w-8 text-muted-foreground/60" />
                  </div>
                  <h3 className="text-lg font-medium text-foreground mb-2">暂无字段配置</h3>
                  <p className="text-muted-foreground mb-4">请先保存表配置，然后添加字段配置</p>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}