'use client'

import React, { useState } from 'react'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'

import { use#(className)TableData, useDelete#(className), useBatchDelete#(className)s } from './#(entityName).hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
import { DataTable, type TableColumn } from '@/components/DataTable'
import { ActionMenu } from '@/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
#set(hasDictFields = false)
#for(field : queryFields)
#if(field.dictCode && getSearchFieldType(field) == "select")
#set(hasDictFields = true)
#break
#end
#end
#if(hasDictFields)
import { useDictData } from '@/hooks/useDictData'
#end
import { DictLabel } from '@/components/DictLabel'

import type { #(className) } from './#(entityName).types'

interface #(className)ListPanelProps {
#if(isTreeStructure)
  selectedNodeId?: number | null
  onEdit?: (item: #(className)) => void
  onDelete?: (item: #(className)) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
#else
  onEdit?: (item: #(className)) => void
  onDelete?: (item: #(className)) => void
  onAdd?: () => void
#end
}

export function #(className)ListPanel({ 
#if(isTreeStructure)
  selectedNodeId, 
#end
  onEdit, 
  onDelete, 
  onAdd,
#if(isTreeStructure)
  onClearSelection
#end
}: #(className)ListPanelProps) {
#if(hasDictFields)
  // 加载字典数据
#for(field : queryFields)
#if(field.dictCode && getSearchFieldType(field) == "select")
  const { data: #(field.javaFieldName)Options } = useDictData('#(field.dictCode)')
#end
#end

#end
  // 构建搜索字段配置（动态加载字典选项）
  const searchFields: SearchField[] = React.useMemo(() => [
#for(field : queryFields)
    {
      key: '#(field.javaFieldName)',
      label: '#(field.fieldLabel)',
      type: '#(getSearchFieldType(field))',
      placeholder: '请#if(getSearchFieldType(field) == "select")选择#else输入#end#(field.fieldLabel)',
#if(field.dictCode && getSearchFieldType(field) == "select")
      options: #(field.javaFieldName)Options?.map(item => ({
        label: item.dictLabel,
        value: item.dictValue
      })) || [],
#end
    },
#end
  ], [#set(dictFieldCount = 0)#for(field : queryFields)#if(field.dictCode && getSearchFieldType(field) == "select")#set(dictFieldCount = dictFieldCount + 1)#end#end#set(currentIndex = 0)#for(field : queryFields)#if(field.dictCode && getSearchFieldType(field) == "select")#set(currentIndex = currentIndex + 1)#(field.javaFieldName)Options#if(currentIndex < dictFieldCount), #end#end#end])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
#for(field : listFields)
    { key: '#(field.javaFieldName)', label: '#(field.fieldLabel)', visible: true, width: '#if(field.listWidth)#(field.listWidth)#else#end'},
#end
  ]

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

#if(isTreeStructure)
  // 添加额外的参数（不在搜索表单中的）
  // 使用 ref 来跟踪上一次的 selectedNodeId，避免不必要的更新
  const prevSelectedNodeIdRef = React.useRef<number | null | undefined>(undefined)
  
  React.useEffect(() => {
    // 只在 selectedNodeId 真正变化时才更新
    if (prevSelectedNodeIdRef.current !== selectedNodeId) {
      prevSelectedNodeIdRef.current = selectedNodeId
      
      if (selectedNodeId !== undefined) {
        ;(updateParams as any)({
          pageNum: 1, // 重置到第一页
          #(parentIdField): selectedNodeId || undefined,
        })
      }
    }
  }, [selectedNodeId, updateParams])
#end

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = use#(className)TableData(queryParams as any)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 同步URL参数
  const handleParamsUpdate = (newParams: Record<string, any>) => {
    ;(updateParams as any)(newParams)
  }

  // 选择操作
  const selectAll = (checked: boolean) => {
    setSelectedIds(checked ? data.map(item => item.id) : [])
  }

  const selectOne = (id: number, checked: boolean) => {
    setSelectedIds(prev => 
      checked ? [...prev, id] : prev.filter(selectedId => selectedId !== id)
    )
  }

  const clearSelection = () => {
    setSelectedIds([])
  }

  // CRUD 操作
  const deleteMutation = useDelete#(className)()
  const batchDeleteMutation = useBatchDelete#(className)s()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<#(className)>()
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 表格操作
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
  const openEditDialog = (record: #(className)) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const handleDelete = async (record: #(className)) => {
    if (onDelete) {
      onDelete(record)
    } else {
      // 打开删除确认对话框
      deleteDialog.openDialog(record)
    }
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        // 错误已在 mutation 中处理
      }
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    // 弹出批量删除确认对话框
    setBatchDeleteDialogOpen(true)
  }

  // 确认批量删除
  const confirmBatchDelete = async () => {
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  // 渲染单元格内容
  const renderCell = (record: #(className), columnKey: string) => {
    switch (columnKey) {
#for(field : listFields)
#if(field.dictCode)
      case '#(field.javaFieldName)':
        return (
          <DictLabel 
            dictCode="#(field.dictCode)" 
            value={record.#(field.javaFieldName)}
            mode="badge"
            useTagColor={true}
          />
        )
#elseif(field.javaType == "Date" || field.javaType == "LocalDateTime")
      case '#(field.javaFieldName)':
        return record.#(field.javaFieldName) ? new Date(record.#(field.javaFieldName)).toLocaleString() : '-'
#end
#end
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: #(className)) => (
    <ActionMenu
      record={record}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )

#if(isTreeStructure)
  // 获取当前选中节点的名称（用于显示过滤状态）
  const getSelectedNodeName = () => {
    if (!selectedNodeId || !data) return null
    
    const selectedNode = data.find((item: #(className)) => item.id === selectedNodeId)
    return selectedNode ? `ID: ${selectedNode.id}` : `ID: ${selectedNodeId}`
  }
#end

  return (
    <div className="h-full flex flex-col overflow-hidden bg-white">
#if(isTreeStructure)
      {/* 过滤状态提示 */}
      {selectedNodeId && (
        <div className="px-2 pt-2 shrink-0">
          <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-sm font-medium text-blue-800">
                  当前查看：{getSelectedNodeName()} 下的子项
                </span>
              </div>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => {
                  // 清除过滤，显示所有数据
                  handleParamsUpdate({ pageNum: 1, #(parentIdField): undefined })
                  // 通知父组件清除选择状态
                  onClearSelection?.()
                }}
                className="text-blue-600 hover:text-blue-800"
              >
                显示所有数据
              </Button>
            </div>
          </div>
        </div>
      )}
#end

      {/* 搜索表单 */}
      <div className="px-2 pb-4 shrink-0" style={{ paddingTop: #if(isTreeStructure)selectedNodeId ? '0' : #end'8px' }}>
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
#if(isTreeStructure)
              ...(selectedNodeId && { #(parentIdField): selectedNodeId })
#end
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
          defaultVisibleCount={4}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map(col => ({
                key: col.key,
                label: col.label,
                visible: col.visible
              }))}
              onColumnChange={(updatedColumns) => {
                const newVisibleColumns = visibleColumns.map(col => {
                  const updated = updatedColumns.find(c => c.key === col.key)
                  return updated ? { ...col, visible: updated.visible } : col
                })
                setVisibleColumns(newVisibleColumns)
              }}
            />
          }
        />
      </div>

      {/* 数据表格容器 - 使用auto模式，无内部垂直滚动 */}
      <div className="flex-1 overflow-y-auto">
        <div className="px-2 pb-2">
          <DataTable
            data={data || []}
            columns={visibleColumns}
            loading={loading}
            error={error}
            selectedIds={selectedIds}
            onSelectAll={handleSelectAll}
            onSelectOne={handleSelectOne}
            getRowId={(record) => record.id}
            renderCell={renderCell}
            renderActions={renderActions}
            scrollMode="auto"
          />
          
          {/* 分页组件 */}
          <div className="mt-4">
            <Pagination
              current={(queryParams as any).pageNum || 1}
              pageSize={(queryParams as any).pageSize || 10}
              total={total}
              onPageChange={(pageNum: number) => 
                handleParamsUpdate({ pageNum })
              }
              onPageSizeChange={(pageSize: number) => 
                handleParamsUpdate({ pageNum: 1, pageSize })
              }
            />
          </div>
        </div>
      </div>

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: #(className)) => {
          return `ID: ${item?.id}`
        }}
      />

      {/* 批量删除确认对话框 */}
      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedIds.length}
        onConfirm={confirmBatchDelete}
        loading={batchDeleteMutation.isPending}
      />
    </div>
  )
}