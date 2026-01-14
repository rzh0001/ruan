'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useEffect, useState, useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, DictSelectField, SelectField, type SelectOption } from '@/modules/commons/components/FormField'
import { COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
import { columnConfigApi } from '@/modules/dev/columnConfig/columnConfig.api'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'
import type { DevColumnConfig } from '@/modules/dev/columnConfig/columnConfig.types'

// 表单验证Schema
const tableConfigSchema = z.object({
  tableName: z.string().max(100, '表名长度不能超过100个字符').min(1, '表名不能为空'),
  tableComment: z.string().max(500, '表注释长度不能超过500个字符').optional(),
  moduleName: z.string().max(50, '模块名称长度不能超过50个字符').min(1, '模块名称不能为空'),
  packageName: z.string().max(200, '包名长度不能超过200个字符').min(1, '包名不能为空'),
  className: z.string().max(100, '类名长度不能超过100个字符').min(1, '类名不能为空'),
  functionName: z.string().max(100, '功能名称长度不能超过100个字符').min(1, '功能名称不能为空'),
  isTree: z.number().optional(),
  treeNodeField: z.string().max(100, '树节点字段名长度不能超过100个字符').optional(),
  treeNameField: z.string().max(100, '树节点名称字段长度不能超过100个字符').optional(),
  treeCodeField: z.string().max(100, '树节点编码字段长度不能超过100个字符').optional(),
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
  const [columnFields, setColumnFields] = useState<DevColumnConfig[]>([])
  const [loadingFields, setLoadingFields] = useState(false)
  
  const form = useForm<TableConfigFormData>({
    resolver: zodResolver(tableConfigSchema),
    defaultValues: {
      tableName: initialData?.tableName || defaultTableName || '',
      tableComment: initialData?.tableComment || '',
      moduleName: initialData?.moduleName || '',
      packageName: initialData?.packageName || '',
      className: initialData?.className || '',
      functionName: initialData?.functionName || '',
      isTree: initialData?.isTree ?? 0, // 使用 ?? 而不是 ||，确保 0 值也能正确处理
      treeNodeField: initialData?.treeNodeField || '',
      treeNameField: initialData?.treeNameField || '',
      treeCodeField: initialData?.treeCodeField || '',
    },
  })

  // 监听表单变化
  const { watch, reset } = form
  const isTreeValue = watch('isTree')
  
  // 支持多种值类型的判断：数字1或字符串'1'都表示启用树形结构
  const isTree = isTreeValue === 1 || String(isTreeValue) === '1'
  
  // 获取字段配置数据
  useEffect(() => {
    const fetchColumnFields = async () => {
      if (initialData?.id) {
        setLoadingFields(true)
        try {
          const response = await columnConfigApi.getList({ configId: initialData.id })
          setColumnFields(response.data || [])
        } catch (error) {
          console.error('获取字段配置失败:', error)
          setColumnFields([])
        } finally {
          setLoadingFields(false)
        }
      }
    }
    
    fetchColumnFields()
  }, [initialData?.id])

  // 转换字段配置为选择选项
  const fieldOptions: SelectOption[] = useMemo(() => {
    return columnFields.map((column) => ({
      label: `${column.columnName} (${column.fieldLabel || column.columnComment || '无注释'})`,
      value: column.columnName
    }))
  }, [columnFields])
  
  // 当初始数据变化时，重置表单
  useEffect(() => {
    // 无论 initialData 是否存在，都重置表单
    // 这样可以确保当 initialData 从 undefined 变为有值时，表单能正确更新
    reset({
      tableName: initialData?.tableName || defaultTableName || '',
      tableComment: initialData?.tableComment || '',
      moduleName: initialData?.moduleName || '',
      packageName: initialData?.packageName || '',
      className: initialData?.className || '',
      functionName: initialData?.functionName || '',
      isTree: initialData?.isTree ?? 0,
      treeNodeField: initialData?.treeNodeField || '',
      treeNameField: initialData?.treeNameField || '',
      treeCodeField: initialData?.treeCodeField || '',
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
              name="isTree"
              label="树形结构"
              dictCode={COMMON_DICT_CODES.YES_NO}
              valueType="number"
              placeholder="请选择是否树形结构"
              disabled={loading}
            />
          </div>
        </div>

        {/* 树形结构配置 - 只有选择了树形结构才显示 */}
        {isTree && (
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

        <div className={compact ? "flex justify-end gap-2 pt-4 border-gray-200" : "flex justify-end gap-3 pt-6 border-gray-200"}>
          <Button type="button" variant="outline" onClick={onCancel} size={compact ? "default" : "lg"}>
            取消
          </Button>
          <Button type="submit" disabled={loading} size={compact ? "default" : "lg"}>
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}