'use client'

import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useEffect, useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, DictSelectField, SelectClearField, TableSelectField, type SelectClearOption, type TableSelectOption } from '@/components/form'
import { useColumnConfigTableData, useTableColumns, useAvailableTables } from './tableConfig.hooks'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'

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
}

export function TableConfigForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false,
  defaultTableName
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
  const { reset } = form
  const generationModeValue = useWatch({ control: form.control, name: 'generationMode' })
  
  // 判断当前生成模式
  const isTreeMode = generationModeValue === 2
  const isParentChildMode = generationModeValue === 3
  
  // 获取可用表列表
  const { availableTables, loading: loadingTables } = useAvailableTables()
  
  // 转换为表选择选项
  const tableOptions: TableSelectOption[] = useMemo(() => {
    return availableTables.map((table) => ({
      tableName: table.tableName,
      tableComment: table.tableComment,
      tableType: table.tableType,
      schemaName: table.schemaName
    }))
  }, [availableTables])
  
  // 使用React Query hook获取字段配置数据，避免重复请求
  const { data: columnFieldsResult, isLoading: loadingFields } = useColumnConfigTableData(
    { configId: initialData?.id || 0 }
  )
  // 转换字段配置为选择选项（母表字段）
  const fieldOptions: SelectClearOption[] = useMemo(() => {
    const columns = columnFieldsResult?.data || []
    return columns.map((column) => ({
      label: `${column.columnName} (${column.fieldLabel || column.columnComment || '无注释'})`,
      value: column.columnName
    }))
  }, [columnFieldsResult])

  // 监听子表名称变化，动态加载子表字段
  const childTableName = useWatch({ control: form.control, name: 'childTable' })
  const { data: childTableColumnsResult, isLoading: loadingChildTableFields } = useTableColumns(
    childTableName || '',
    { enabled: !!childTableName && isParentChildMode }
  )
  // 转换子表字段为选择选项
  const childFieldOptions: SelectClearOption[] = useMemo(() => {
    const columns = childTableColumnsResult?.data || []
    return columns.map((column) => ({
      label: `${column.columnName} (${column.columnComment || '无注释'})`,
      value: column.columnName
    }))
  }, [childTableColumnsResult])
  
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

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          {/* 基础信息 */}
          <div className="space-y-4">
            <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
              <div className="w-1 h-6 bg-blue-500 rounded-full"></div>
              <h3 className="text-lg font-semibold text-gray-900">基础信息</h3>
            </div>
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-x-6 gap-y-4">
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
            <div className="space-y-4">
              <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
                <div className="w-1 h-6 bg-orange-500 rounded-full"></div>
                <h3 className="text-lg font-semibold text-gray-900">树形结构配置</h3>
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
                <div className="grid grid-cols-1 lg:grid-cols-3 gap-x-6 gap-y-4">
                  <SelectClearField
                    control={form.control}
                    name="treeNodeField"
                    label="节点字段"
                    options={fieldOptions}
                    placeholder="请选择节点字段"
                    loading={loadingFields}
                    disabled={loading}
                    emptyText="暂无字段配置数据"
                  />

                  <SelectClearField
                    control={form.control}
                    name="treeNameField"
                    label="名称字段"
                    options={fieldOptions}
                    placeholder="请选择名称字段"
                    loading={loadingFields}
                    disabled={loading}
                    emptyText="暂无字段配置数据"
                  />

                  <SelectClearField
                    control={form.control}
                    name="treeCodeField"
                    label="编码字段"
                    options={fieldOptions}
                    placeholder="请选择编码字段"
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
            <div className="space-y-4">
              <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
                <div className="w-1 h-6 bg-purple-500 rounded-full"></div>
                <h3 className="text-lg font-semibold text-gray-900">母子表模式配置</h3>
                <span className="text-xs text-gray-500 bg-purple-50 px-2 py-1 rounded">仅母子表模式需要配置</span>
              </div>
              
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-x-6 gap-y-4">
                {loadingFields ? (
                  <div className="flex items-center justify-center py-8">
                    <div className="flex items-center gap-2 text-gray-500">
                      <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-blue-600"></div>
                      <span className="text-sm">加载母表字段数据中...</span>
                    </div>
                  </div>
                ) : fieldOptions.length === 0 ? (
                  <div className="flex items-center justify-center py-8">
                    <p className="text-sm text-gray-500">暂无母表字段配置数据，请先配置字段信息</p>
                  </div>
                ) : (
                  <SelectClearField
                    control={form.control}
                    name="parentRelationField"
                    label="母表关联字段"
                    options={fieldOptions}
                    placeholder="请选择母表关联字段"
                    loading={loadingFields}
                    disabled={loading}
                    emptyText="暂无字段配置数据"
                  />
                )}

                <TableSelectField
                  control={form.control}
                  name="childTable"
                  label="子表名称"
                  tables={tableOptions}
                  placeholder="请选择子表"
                  disabled={loading}
                  loading={loadingTables}
                  emptyText="暂无表数据"
                />

                {loadingChildTableFields ? (
                  <div className="flex items-center justify-center py-8">
                    <div className="flex items-center gap-2 text-gray-500">
                      <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-blue-600"></div>
                      <span className="text-sm">加载子表字段数据中...</span>
                    </div>
                  </div>
                ) : !childTableName ? (
                  <div className="flex items-center justify-center py-8">
                    <p className="text-sm text-gray-500">请先选择子表</p>
                  </div>
                ) : childFieldOptions.length === 0 ? (
                  <div className="flex items-center justify-center py-8">
                    <p className="text-sm text-gray-500">子表暂无字段数据</p>
                  </div>
                ) : (
                  <SelectClearField
                    control={form.control}
                    name="childRelationField"
                    label="子表关联字段"
                    options={childFieldOptions}
                    placeholder="请选择子表关联字段"
                    loading={loadingChildTableFields}
                    disabled={loading}
                    emptyText="暂无字段数据"
                  />
                )}
              </div>                       
            </div>
          )}

          <div className="flex justify-end space-x-3 pt-6 border-t border-gray-200">
            <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
              取消
            </Button>
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '提交中...' : (initialData ? '更新' : '创建')}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}