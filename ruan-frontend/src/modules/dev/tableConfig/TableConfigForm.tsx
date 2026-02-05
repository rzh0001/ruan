'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useEffect, useState, useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, DictSelectField, SelectField, type SelectOption } from '@/components/form'
import { useCreateTableConfig, useUpdateTableConfig, useColumnConfigTableData, useTableColumns } from './tableConfig.hooks'
import { TableSelectorDialog } from './TableSelectorDialog'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'
import type { DevColumnConfig } from './tableConfig.types'

// 表单验证Schema
const tableConfigSchema = z.object({
  tableName: z.string().max(100, '表名长度不能超过100个字符').min(1, '表名不能为空'),
  tableComment: z.string().max(500, '表注释长度不能超过500个字符').optional(),
  moduleName: z.string().max(50, '模块名称长度不能超过50个字符').min(1, '模块名称不能为空'),
  packageName: z.string().max(200, '包名长度不能超过200个字符').min(1, '包名不能为空'),
  className: z.string().max(100, '类名长度不能超过100个字符').min(1, '类名不能为空'),
  functionName: z.string().max(100, '功能名称长度不能超过100个字符').min(1, '功能名称不能为空'),
  generationMode: z.number().min(1).max(3).optional(),
  isTree: z.number().optional(), // 兼容字段
  treeNodeField: z.string().max(100, '树节点字段名长度不能超过100个字符').optional(),
  treeNameField: z.string().max(100, '树节点名称字段长度不能超过100个字符').optional(),
  treeCodeField: z.string().max(100, '树节点编码字段长度不能超过100个字符').optional(),
  childTable: z.string().max(100, '子表名称长度不能超过100个字符').optional(),
  parentRelationField: z.string().max(100, '母表关联字段名长度不能超过100个字符').optional(),
  childRelationField: z.string().max(100, '子表关联字段名长度不能超过100个字符').optional(),
})

type TableConfigFormData = z.infer<typeof tableConfigSchema>

interface TableConfigFormProps {
  initialData?: DevTableConfig
  onSubmit: (data: TableConfigCreateDto | TableConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
  defaultTableName?: string
  compact?: boolean // 紧凑模式，减少内边距和间距
}

export function TableConfigForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false,
  defaultTableName,
  compact = false
}: TableConfigFormProps) {
  
  const form = useForm<TableConfigFormData>({
    resolver: zodResolver(tableConfigSchema),
    defaultValues: {
      tableName: initialData?.tableName || defaultTableName || '',
      tableComment: initialData?.tableComment || '',
      moduleName: initialData?.moduleName || '',
      packageName: initialData?.packageName || '',
      className: initialData?.className || '',
      functionName: initialData?.functionName || '',
      generationMode: initialData?.generationMode ?? 1, // 默认为普通CRUD
      isTree: initialData?.isTree ?? 0, // 兼容字段
      treeNodeField: initialData?.treeNodeField || '',
      treeNameField: initialData?.treeNameField || '',
      treeCodeField: initialData?.treeCodeField || '',
      childTable: initialData?.childTable || '',
      parentRelationField: initialData?.parentRelationField || '',
      childRelationField: initialData?.childRelationField || '',
    },
  })

  // 监听表单变化
  const { watch, reset } = form
  const generationModeValue = watch('generationMode')
  
  // 判断当前生成模式
  const isTreeMode = generationModeValue === 2
  const isParentChildMode = generationModeValue === 3
  
  // 表选择对话框状态
  const [tableSelectorOpen, setTableSelectorOpen] = useState(false)
  
  // 使用React Query hook获取字段配置数据，避免重复请求
  const { data: columnFieldsResult, isLoading: loadingFields } = useColumnConfigTableData(
    { configId: initialData?.id || 0 }
  )
  const columnFields = columnFieldsResult?.data || []

  // 转换字段配置为选择选项（母表字段）
  const fieldOptions: SelectOption[] = useMemo(() => {
    return columnFields.map((column) => ({
      label: `${column.columnName} (${column.fieldLabel || column.columnComment || '无注释'})`,
      value: column.columnName
    }))
  }, [columnFields])

  // 监听子表名称变化，动态加载子表字段
  const childTableName = watch('childTable')
  const { data: childTableColumnsResult, isLoading: loadingChildTableFields } = useTableColumns(
    childTableName || '',
    { enabled: !!childTableName && isParentChildMode }
  )
  const childTableColumns = childTableColumnsResult?.data || []

  // 转换子表字段为选择选项
  const childFieldOptions: SelectOption[] = useMemo(() => {
    return childTableColumns.map((column) => ({
      label: `${column.columnName} (${column.columnComment || '无注释'})`,
      value: column.columnName
    }))
  }, [childTableColumns])
  
  // 当初始数据变化时，重置表单
  useEffect(() => {
    reset({
      tableName: initialData?.tableName || defaultTableName || '',
      tableComment: initialData?.tableComment || '',
      moduleName: initialData?.moduleName || '',
      packageName: initialData?.packageName || '',
      className: initialData?.className || '',
      functionName: initialData?.functionName || '',
      generationMode: initialData?.generationMode ?? 1,
      isTree: initialData?.isTree ?? 0,
      treeNodeField: initialData?.treeNodeField || '',
      treeNameField: initialData?.treeNameField || '',
      treeCodeField: initialData?.treeCodeField || '',
      childTable: initialData?.childTable || '',
      parentRelationField: initialData?.parentRelationField || '',
      childRelationField: initialData?.childRelationField || '',
    })
  }, [initialData, defaultTableName, reset])

  const handleSubmit = (data: TableConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as TableConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as TableConfigCreateDto)
    }
  }

  // 处理表选择
  const handleTableSelect = (tableName: string) => {
    form.setValue('childTable', tableName)
    // 清空子表关联字段，因为表变了字段也会变
    form.setValue('childRelationField', '')
    setTableSelectorOpen(false)
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className={compact ? "space-y-4" : "space-y-8"}>
        {/* 基础信息 */}
        <div className={compact ? "space-y-3" : "space-y-4"}>
          <div className="flex items-center gap-3 pb-2 border-gray-200">
            <div className="w-1 h-6 bg-blue-500 rounded-full"></div>
            <h3 className={compact ? "text-base font-semibold text-gray-900" : "text-lg font-semibold text-gray-900"}>基础信息</h3>
          </div>
          <div className={compact ? "grid grid-cols-1 md:grid-cols-2 gap-4" : "grid grid-cols-1 md:grid-cols-2 gap-6"}>
            <TextField
              control={form.control}
              name="tableName"
              label="表名"
              required
              placeholder="请输入表名"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="tableComment"
              label="表注释"
              placeholder="请输入表注释"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="moduleName"
              label="模块名称"
              required
              placeholder="请输入模块名称"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="packageName"
              label="包名"
              required
              placeholder="请输入包名"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="className"
              label="类名"
              required
              placeholder="请输入类名"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="functionName"
              label="功能名称"
              required
              placeholder="请输入功能名称"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="generationMode"
              label="生成模式"
              dictCode="dev_generation_mode"
              valueType="number"
              placeholder="请选择生成模式"
              disabled={loading}
            />
          </div>
        </div>

        {/* 树形结构配置 - 只有选择了树形结构才显示 */}
        {isTreeMode && (
          <div className={compact ? "space-y-3" : "space-y-4"}>
            <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
              <div className="w-1 h-6 bg-orange-500 rounded-full"></div>
              <h3 className={compact ? "text-base font-semibold text-gray-900" : "text-lg font-semibold text-gray-900"}>树形结构配置</h3>
              <span className="text-xs text-gray-500 bg-orange-50 px-2 py-1 rounded">仅树形结构需要配置</span>
            </div>
            
            {loadingFields ? (
              <div className="text-center py-4">
                <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600 mx-auto mb-2"></div>
                <p className="text-sm text-gray-500">加载字段数据中...</p>
              </div>
            ) : fieldOptions.length === 0 ? (
              <div className="text-center py-4">
                <p className="text-sm text-gray-500">暂无字段配置数据，请先配置字段信息</p>
              </div>
            ) : (
              <div className={compact ? "grid grid-cols-1 md:grid-cols-2 gap-4" : "grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6"}>
                <SelectField
                  control={form.control}
                  name="treeNodeField"
                  label="节点字段"
                  options={fieldOptions}
                  placeholder="请选择节点字段"
                  allowClear={true}
                  loading={loadingFields}
                  disabled={loading}
                  emptyText="暂无字段配置数据"
                />

                <SelectField
                  control={form.control}
                  name="treeNameField"
                  label="名称字段"
                  options={fieldOptions}
                  placeholder="请选择名称字段"
                  allowClear={true}
                  loading={loadingFields}
                  disabled={loading}
                  emptyText="暂无字段配置数据"
                />

                <SelectField
                  control={form.control}
                  name="treeCodeField"
                  label="编码字段"
                  options={fieldOptions}
                  placeholder="请选择编码字段"
                  allowClear={true}
                  loading={loadingFields}
                  disabled={loading}
                  emptyText="暂无字段配置数据"
                />
              </div>
            )}
          </div>
        )}

        {/* 母子表模式配置 - 只有选择了母子表模式才显示 */}
        {isParentChildMode && (
          <div className={compact ? "space-y-3" : "space-y-4"}>
            <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
              <div className="w-1 h-6 bg-purple-500 rounded-full"></div>
              <h3 className={compact ? "text-base font-semibold text-gray-900" : "text-lg font-semibold text-gray-900"}>母子表模式配置</h3>
              <span className="text-xs text-gray-500 bg-purple-50 px-2 py-1 rounded">仅母子表模式需要配置</span>
            </div>
            
            <div className={compact ? "grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4" : "grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6"}>
              <div className="space-y-2">
                <label className="text-sm font-medium text-gray-700">子表名称</label>
                <div className="flex gap-2">
                  <TextField
                    control={form.control}
                    name="childTable"
                    label=""
                    placeholder="请选择子表"
                    disabled={loading}
                  />
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => setTableSelectorOpen(true)}
                    disabled={loading}
                  >
                    选择表
                  </Button>
                </div>
              </div>

              {loadingFields ? (
                <div className="col-span-2 text-center py-4">
                  <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600 mx-auto mb-2"></div>
                  <p className="text-sm text-gray-500">加载母表字段数据中...</p>
                </div>
              ) : fieldOptions.length === 0 ? (
                <div className="col-span-2 text-center py-4">
                  <p className="text-sm text-gray-500">暂无母表字段配置数据，请先配置字段信息</p>
                </div>
              ) : (
                <>
                  <SelectField
                    control={form.control}
                    name="parentRelationField"
                    label="母表关联字段"
                    options={fieldOptions}
                    placeholder="请选择母表关联字段"
                    allowClear={true}
                    loading={loadingFields}
                    disabled={loading}
                    emptyText="暂无字段配置数据"
                  />

                  {loadingChildTableFields ? (
                    <div className="text-center py-4">
                      <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600 mx-auto mb-2"></div>
                      <p className="text-sm text-gray-500">加载子表字段数据中...</p>
                    </div>
                  ) : !childTableName ? (
                    <div className="text-center py-4">
                      <p className="text-sm text-gray-500">请先选择子表</p>
                    </div>
                  ) : childFieldOptions.length === 0 ? (
                    <div className="text-center py-4">
                      <p className="text-sm text-gray-500">子表暂无字段数据</p>
                    </div>
                  ) : (
                    <SelectField
                      control={form.control}
                      name="childRelationField"
                      label="子表关联字段"
                      options={childFieldOptions}
                      placeholder="请选择子表关联字段"
                      allowClear={true}
                      loading={loadingChildTableFields}
                      disabled={loading}
                      emptyText="暂无字段数据"
                    />
                  )}
                </>
              )}
            </div>
            
            <div className="bg-blue-50 border border-blue-200 rounded-lg p-4">
              <div className="flex items-start gap-3">
                <div className="w-5 h-5 text-blue-600 mt-0.5">
                  <svg fill="currentColor" viewBox="0 0 20 20">
                    <path fillRule="evenodd" d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zm-7-4a1 1 0 11-2 0 1 1 0 012 0zM9 9a1 1 0 000 2v3a1 1 0 001 1h1a1 1 0 100-2v-3a1 1 0 00-1-1H9z" clipRule="evenodd" />
                  </svg>
                </div>
                <div>
                  <h4 className="text-sm font-medium text-blue-900 mb-1">母子表模式说明</h4>
                  <p className="text-sm text-blue-700">
                    母子表模式用于生成母表的管理代码，母表会自动生成"维护数据"按钮。
                    例如：sys_dict（母表）的 dict_code 字段关联 sys_dict_data（子表）的 dict_code 字段。
                    点击"维护数据"按钮会跳转到子表管理页面，并自动过滤对应的数据。
                  </p>
                </div>
              </div>
            </div>
          </div>
        )}

        <div className={compact ? "flex justify-end gap-2 pt-4 border-gray-200" : "flex justify-end gap-3 pt-6 border-gray-200"}>
          <Button type="button" variant="outline" onClick={onCancel} size={compact ? "default" : "lg"}>
            取消
          </Button>
          <Button type="submit" disabled={loading} size={compact ? "default" : "lg"}>
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>

      {/* 表选择对话框 */}
      <TableSelectorDialog
        open={tableSelectorOpen}
        onOpenChange={setTableSelectorOpen}
        onTableSelect={handleTableSelect}
        loading={loading}
      />
    </Form>
  )
}