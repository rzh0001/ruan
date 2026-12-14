'use client'

import React, { useState } from 'react'
import {Button} from '@/components/ui/button'
import {useSysDictDataTableData, useDeleteSysDictData, useBatchDeleteSysDictDatas, useSysDictDataTree} from './sysDictData.data'
import {SearchForm, type SearchField} from '@/components/SearchForm'
import {BatchActions} from '@/components/BatchActions'
import {formatDateTime} from '@/modules/commons/utils/date-utils'
import dynamic from 'next/dynamic'
import type {DataTable as DataTableComponent, TableColumn} from '@/components/DataTable'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ColumnControl} from '@/components/ColumnControl'
import {Pagination} from '@/components/Pagination'
import {useUrlSearchParams} from '@/hooks/useUrlSearchParams'
import {useForceRefresh} from '@/hooks/useForceRefresh'
import {useParamsUpdate} from '@/hooks/useParamsUpdate'
import {useSelection} from '@/hooks/useSelection'
import {useTableActions} from '@/hooks/useTableActions'
import {usePermission} from '@/hooks/usePermission'
import {useQuery} from '@tanstack/react-query'
import {sysDictApi} from '@/modules/system/sysDict/sysDict.data'
import type {SysDictData, SysDictDataTreeVO, SysDictDataCreateDto, SysDictDataUpdateDto} from './sysDictData.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {useMemo} from 'react'
import {Form, FormControl, FormField, FormItem, FormMessage} from '@/components/ui/form'

import {TextField, NumberField, SelectClearField} from '@/components/form'

import {Input} from '@/components/ui/input'
import {RecordDetailDialog, EmptyValue, type DetailField} from '@/components/RecordDetailDialog'



const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent












interface SysDictDataListPanelProps {
  selectedDictCode?: string | null
  onEdit?: (item: SysDictData) => void
  onDelete?: (item: SysDictData) => void
  onClearSelection?: () => void
  /** 是否显示过滤状态提示条（在独立页面中可隐藏，因为上下文已清晰） */
  showFilterBanner?: boolean
}

export function SysDictDataListPanel({ 
  selectedDictCode, 
  onEdit, 
  onDelete,
  onClearSelection,
  showFilterBanner = true,
}: SysDictDataListPanelProps) {
  // 构建搜索字段配置
  const searchFields: SearchField[] = React.useMemo(() => [
    {
      key: 'dictLabel',
      label: '数据标签',
      type: 'text',
      placeholder: '请输入数据标签',
    },
  ], [])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
    { key: 'id', label: '字典数据ID', visible: false, width: '80'},
    { key: 'dictCode', label: '字典标识', visible: true, width: '150'},
    { key: 'dictLabel', label: '数据标签', visible: true, width: '150'},
    { key: 'dictValue', label: '数据键值', visible: true, width: '150'},
    { key: 'parentId', label: '上级节点', visible: true, width: '150'},
    { key: 'sortOrder', label: '显示顺序', visible: true, width: '150'},
    { key: 'tagColor', label: '标签颜色', visible: true, width: '150'},
    { key: 'created', label: '创建时间', visible: true, width: '160'},
    { key: 'updated', label: '更新时间', visible: true, width: '160'},
  ]

  // 强制刷新机制
  const { trigger: forceRefreshTrigger, forceRefresh } = useForceRefresh()

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  
  // 参数更新处理
  const { handleParamsUpdate, handleSystemParamsUpdate } = useParamsUpdate(updateParams, forceRefresh)

  // 获取选中字典的名称（用于显示过滤状态）
  const { data: selectedDict } = useQuery({
    queryKey: ['sysDict', 'byCode', selectedDictCode],
    queryFn: async () => {
      if (!selectedDictCode) return null
      const res = await sysDictApi.getList({ dictCode: selectedDictCode, pageNum: 1, pageSize: 1 })
      return res.data?.records?.[0] || null
    },
    enabled: !!selectedDictCode,
  })

  // 当 selectedDictCode 变化时，更新查询参数
  React.useEffect(() => {
    if (selectedDictCode) {
      handleSystemParamsUpdate({ pageNum: 1, dictCode: selectedDictCode })
    } else {
      handleSystemParamsUpdate({ pageNum: 1, dictCode: undefined })
    }
  }, [selectedDictCode, handleSystemParamsUpdate])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysDictDataTableData(queryParams, forceRefreshTrigger)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    selectedCount
  } = useSelection(data)

  // 表格操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete,
    confirmBatchDelete
  } = useTableActions()

  // CRUD 操作
  const deleteMutation = useDeleteSysDictData()
  const batchDeleteMutation = useBatchDeleteSysDictDatas()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysDictData>()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<SysDictData | null>(null)

  const { hasPermission } = usePermission()

  // 表格操作
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: string, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
  const openEditDialog = (record: SysDictData) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const openDetailDialog = (record: SysDictData) => setDetailItem(record)

  // 双击行查看详情同样需要「查看」权限，与操作菜单的 viewPermission 保持一致（fail-closed）
  const handleRowDoubleClick = (record: SysDictData) => {
    if (hasPermission('system:dictData:view')) {
      openDetailDialog(record)
    }
  }

  const handleDelete = async (record: SysDictData) => {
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
      } catch {
        // 错误已在 mutation 中处理
      }
    }
  }

  const handleBatchDeleteAction = async () => {
    handleBatchDelete(selectedIds)
  }

  // 确认批量删除
  const confirmBatchDeleteAction = async () => {
    await confirmBatchDelete(selectedIds, batchDeleteMutation.mutateAsync, clearSelection)
  }

  // 渲染单元格内容
  const renderCell = (record: SysDictData, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? formatDateTime(record.created) : '-'
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      case 'tagColor':
        return record.tagColor ? (
          <div className="flex items-center gap-2">
            <span
              className="inline-block w-4 h-4 rounded-full border border-border shrink-0"
              style={{ backgroundColor: record.tagColor }}
            />
            <span className="text-muted-foreground">{record.tagColor}</span>
          </div>
        ) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  const detailDate = (value?: string) =>
    value ? formatDateTime(value) : <EmptyValue />

  const detailFields: DetailField<SysDictData>[] = [
    { label: '字典标识', key: 'dictCode' },
    { label: '数据标签', key: 'dictLabel' },
    { label: '数据键值', key: 'dictValue' },
    { label: '上级节点', key: 'parentLabel' },
    { label: '显示顺序', key: 'sortOrder' },
    { label: '标签颜色', key: 'tagColor', render: (record) => renderCell(record, 'tagColor') },
    { label: '备注', key: 'remark', span: 2 },
    { label: '创建时间', key: 'created', render: (record) => detailDate(record.created) },
    { label: '更新时间', key: 'updated', render: (record) => detailDate(record.updated) },
  ]

  // 操作配置（列表下拉与详情按钮组共用同一份定义）
  const getActionProps = (record: SysDictData): ActionMenuProps<SysDictData> => ({
    record,
    onView: () => openDetailDialog(record),
    onEdit: () => openEditDialog(record),
    onDelete: () => handleDelete(record),
    viewPermission: 'system:dictData:view',
    editPermission: 'system:dictData:update',
    deletePermission: 'system:dictData:delete',
  })

  // 渲染操作菜单（列表行）
  const renderActions = (record: SysDictData) => (
    <ActionMenu {...getActionProps(record)} />
  )

  // 获取当前选中字典的名称（用于显示过滤状态）
  const getSelectedDictName = () => {
    if (!selectedDictCode) return null
    return selectedDict ? `${selectedDict.dictName}（${selectedDict.dictCode}）` : selectedDictCode
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {showFilterBanner && selectedDictCode && (
        <div className="shrink-0">
          <div className="bg-primary/5 border border-primary/20 p-3 mb-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-sm font-medium text-primary">
                  当前查看：{getSelectedDictName()}
                </span>
              </div>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => {
                  handleSystemParamsUpdate({ pageNum: 1, dictCode: undefined })
                  onClearSelection?.()
                }}
                className="text-primary hover:text-primary/80"
              >
                显示所有数据
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 搜索表单 */}
      <div className="mb-4 shrink-0">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
              ...(selectedDictCode && { dictCode: selectedDictCode })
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

      {/* 数据表格 */}
      <div className="flex-1 overflow-y-auto">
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
          onRowDoubleClick={handleRowDoubleClick}
          scrollMode="auto"
        />
      </div>

      {/* 分页 */}
      <div className="mt-4 flex-shrink-0">
        <Pagination
          current={Number((queryParams).pageNum) || 1}
          pageSize={Number((queryParams).pageSize) || 10}
          total={total}
          onPageChange={(pageNum: number) => 
            handleParamsUpdate({ pageNum })
          }
          onPageSizeChange={(pageSize: number) => 
            handleParamsUpdate({ pageNum: 1, pageSize })
          }
        />
      </div>

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedCount}
        onBatchDelete={handleBatchDeleteAction}
        onClearSelection={clearSelection}
        deletePermission="system:dictData:delete"
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDictData) => {
          return `ID: ${item?.id}`
        }}
      />

      {/* 批量删除确认对话框 */}
      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedCount}
        onConfirm={confirmBatchDeleteAction}
        loading={batchDeleteMutation.isPending}
      />

      {/* 双击行 / 查看详情 */}
      <RecordDetailDialog
        open={detailItem !== null}
        onOpenChange={(open) => {
          if (!open) setDetailItem(null)
        }}
        title="字典数据详情"
        record={detailItem}
        recordName={detailItem?.dictLabel}
        variant="descriptions"
        subtitle={
          detailItem
            ? `${detailItem.dictLabel} · ${detailItem.dictCode}`
            : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            项
          </div>
        }
        fields={detailFields}
        footer={
          detailItem ? (
            <DetailActionButtons
              {...getActionProps(detailItem)}
              onBeforeAction={() => setDetailItem(null)}
            />
          ) : null
        }
      />
    </div>
  )
}

// 表单验证模式
const sysDictDataSchema = z.object({
  dictCode: z.string().max(100, '长度不能超过100个字符').min(1, '字典标识不能为空'),
  dictLabel: z.string().max(100, '长度不能超过100个字符').min(1, '数据标签不能为空'),
  dictValue: z.string().max(100, '长度不能超过100个字符').min(1, '数据键值不能为空'),
  parentId: z.string().nullable().optional(),
  sortOrder: z.number().int('请输入整数'),
  tagColor: z.string().max(100, '长度不能超过100个字符').optional(),
  remark: z.string().max(500, '长度不能超过500个字符').optional(),
})

type SysDictDataFormData = z.infer<typeof sysDictDataSchema>

interface SysDictDataFormProps {
  initialData?: SysDictData
  initialDictCode?: string // 预设的字典标识，用于新增时自动带入
  onSubmit: (data: SysDictDataCreateDto | SysDictDataUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysDictDataForm({ initialData, initialDictCode, onSubmit, onCancel, loading }: SysDictDataFormProps) {
  // 获取树形数据
  const { data: treeData = [], isLoading: treeLoading } = useSysDictDataTree()

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: '' }]
    
    const flattenTree = (nodes: SysDictDataTreeVO[], level = 0): void => {
      nodes.forEach(node => {
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${node.dictLabel}`,
          value: node.id
        })
        
        if (node.children && node.children.length > 0) {
          flattenTree(node.children, level + 1)
        }
      })
    }
    
    flattenTree(treeData)
    return options
  }, [treeData])

  const form = useForm<SysDictDataFormData>({
    resolver: zodResolver(sysDictDataSchema),
    defaultValues: {
      dictCode: initialData?.dictCode ?? initialDictCode ?? '',
      dictLabel: initialData?.dictLabel ?? '',
      dictValue: initialData?.dictValue ?? '',
      parentId: initialData?.parentId ?? null,
      sortOrder: initialData?.sortOrder ?? 0,
      tagColor: initialData?.tagColor ?? '',
      remark: initialData?.remark ?? '',
    },
  })

  const handleSubmit = (data: SysDictDataFormData) => {
    const parentId = (data.parentId === '' || data.parentId == null) ? null : data.parentId
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        parentId,
        id: initialData.id,
        version: initialData.version,
      } as SysDictDataUpdateDto)
    } else {
      // 创建模式
      onSubmit({ ...data, parentId } as SysDictDataCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="dictCode"
              label="字典标识"
              required
              placeholder="请输入字典标识"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictLabel"
              label="数据标签"
              required
              placeholder="请输入数据标签"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictValue"
              label="数据键值"
              required
              placeholder="请输入数据键值"
              disabled={loading}
            />
            <SelectClearField
              control={form.control}
              name="parentId"
              label="上级节点"
              options={parentOptions}
              placeholder="请选择上级节点"
              disabled={loading || treeLoading}
            />
            <NumberField
              control={form.control}
              name="sortOrder"
              label="显示顺序"
              required
              placeholder="请输入显示顺序"
              disabled={loading}
            />
            <FormField
              control={form.control}
              name="tagColor"
              render={({ field }) => (
                <FormItem>
                  <div className="flex items-center gap-4">
                    <label className="text-center text-sm font-medium w-24 shrink-0 flex items-center justify-center">
                      标签颜色
                    </label>
                    <div className="flex-1 flex items-center gap-2">
                      <span className="text-red-500 w-3 text-center shrink-0" />
                      <div className="flex-1 flex items-center gap-2">
                        <input
                          type="color"
                          value={field.value || '#1890ff'}
                          onChange={(e) => field.onChange(e.target.value)}
                          className="h-9 w-12 rounded-(--radius-ui-btn) border border-input bg-background px-0.5 cursor-pointer shrink-0"
                          disabled={loading}
                        />
                        <FormControl>
                          <Input
                            placeholder="#1890ff"
                            disabled={loading}
                            className="w-full"
                            {...field}
                          />
                        </FormControl>
                      </div>
                    </div>
                  </div>
                  <div className="ml-28">
                    <FormMessage />
                  </div>
                </FormItem>
              )}
            />
            <TextField
              control={form.control}
              name="remark"
              label="备注"
              placeholder="请输入备注"
              disabled={loading}
            />
          </div>

          <div className="flex justify-end space-x-3 pt-6 border-t border-border">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '保存中...' : (initialData ? '更新' : '创建')}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
