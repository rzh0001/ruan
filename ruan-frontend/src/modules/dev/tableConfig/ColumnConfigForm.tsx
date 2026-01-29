'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useEffect, forwardRef, useImperativeHandle } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectField } from '@/components/form'
import { DictCodeField } from '@/components/form'
import { 
  FORM_TYPE_OPTIONS, 
  QUERY_TYPE_OPTIONS, 
  JAVA_TYPE_OPTIONS, 
  COLUMN_TYPE_OPTIONS, 
  YES_NO_OPTIONS 
} from './tableConfig.constants'
import type { DevColumnConfig, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './tableConfig.types'

// 表单验证Schema
const columnConfigSchema = z.object({
  configId: z.number().min(1, '配置ID不能为空'),
  columnName: z.string().max(100, '数据库字段名长度不能超过100个字符').min(1, '数据库字段名不能为空'),
  columnType: z.string().max(100, '数据库字段类型长度不能超过100个字符').min(1, '数据库字段类型不能为空'),
  columnLength: z.number().optional(),
  isNullable: z.number().min(0, '是否可为空不能为空'),
  columnDefault: z.string().max(500, '默认值长度不能超过500个字符').optional(),
  columnComment: z.string().max(500, '字段注释长度不能超过500个字符').optional(),
  isPrimaryKey: z.number().optional(),
  javaFieldName: z.string().max(100, 'Java字段名长度不能超过100个字符').min(1, 'Java字段名不能为空'),
  javaType: z.string().max(100, 'Java类型长度不能超过100个字符').min(1, 'Java类型不能为空'),
  fieldLabel: z.string().max(100, '字段显示名称长度不能超过100个字符').min(1, '字段显示名称不能为空'),
  fieldDescription: z.string().max(500, '字段描述长度不能超过500个字符').optional(),
  sortOrder: z.number().optional(),
  formType: z.string().max(50, '表单类型长度不能超过50个字符').optional(),
  isRequired: z.number().optional(),
  isEditable: z.number().optional(),
  isQueryField: z.number().optional(),
  queryType: z.string().max(50, '查询类型长度不能超过50个字符').optional(),
  isListShow: z.number().optional(),
  isDefaultShow: z.number().optional(),
  listWidth: z.number().optional(),
  isSortable: z.number().optional(),
  dictCode: z.string().max(100, '数据字典编码长度不能超过100个字符').optional(),
  isIgnored: z.number().optional(),
  isEditable: z.number().optional(),
})

type ColumnConfigFormData = z.infer<typeof columnConfigSchema>

interface ColumnConfigFormProps {
  initialData?: DevColumnConfig
  defaultConfigId?: number
  onSubmit: (data: ColumnConfigCreateDto | ColumnConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
  /** 表名，用于快速添加字典 */
  tableName?: string
  /** 表单引用回调 */
  onFormRef?: (ref: { getValues: () => any } | null) => void
}

export const ColumnConfigForm = forwardRef<
  { getValues: () => any },
  ColumnConfigFormProps
>(function ColumnConfigForm({ 
  initialData, 
  defaultConfigId,
  onSubmit, 
  onCancel, 
  loading = false,
  tableName,
  onFormRef
}, ref) {
  const form = useForm<ColumnConfigFormData>({
    resolver: zodResolver(columnConfigSchema),
    defaultValues: {
      configId: initialData?.configId || defaultConfigId,
      columnName: initialData?.columnName || '',
      columnType: initialData?.columnType || '',
      columnLength: initialData?.columnLength,
      isNullable: initialData?.isNullable ?? 0,
      columnDefault: initialData?.columnDefault || '',
      columnComment: initialData?.columnComment || '',
      isPrimaryKey: initialData?.isPrimaryKey ?? 0,
      javaFieldName: initialData?.javaFieldName || '',
      javaType: initialData?.javaType || '',
      fieldLabel: initialData?.fieldLabel || '',
      fieldDescription: initialData?.fieldDescription || '',
      sortOrder: initialData?.sortOrder,
      formType: initialData?.formType || '',
      isRequired: initialData?.isRequired ?? 0,
      isEditable: initialData?.isEditable ?? 1,
      isQueryField: initialData?.isQueryField ?? 0,
      queryType: initialData?.queryType || '',
      isListShow: initialData?.isListShow ?? 1,
      isDefaultShow: initialData?.isDefaultShow ?? 1,
      listWidth: initialData?.listWidth,
      isSortable: initialData?.isSortable ?? 0,
      dictCode: initialData?.dictCode || '',
      isIgnored: initialData?.isIgnored ?? 0,
      isEditable: initialData?.isEditable ?? 1,
    },
  })

  // 当 initialData 变化时重置表单数据
  useEffect(() => {
    if (initialData) {
      form.reset({
        configId: initialData.configId || defaultConfigId,
        columnName: initialData.columnName || '',
        columnType: initialData.columnType || '',
        columnLength: initialData.columnLength,
        isNullable: initialData.isNullable ?? 0,
        columnDefault: initialData.columnDefault || '',
        columnComment: initialData.columnComment || '',
        isPrimaryKey: initialData.isPrimaryKey ?? 0,
        javaFieldName: initialData.javaFieldName || '',
        javaType: initialData.javaType || '',
        fieldLabel: initialData.fieldLabel || '',
        fieldDescription: initialData.fieldDescription || '',
        sortOrder: initialData.sortOrder,
        formType: initialData.formType || '',
        isRequired: initialData.isRequired ?? 0,
        isEditable: initialData.isEditable ?? 1,
        isQueryField: initialData.isQueryField ?? 0,
        queryType: initialData.queryType || '',
        isListShow: initialData.isListShow ?? 1,
        isDefaultShow: initialData.isDefaultShow ?? 1,
        listWidth: initialData.listWidth,
        isSortable: initialData.isSortable ?? 0,
        dictCode: initialData.dictCode || '',
        isIgnored: initialData.isIgnored ?? 0,
        isEditable: initialData.isEditable ?? 1,
      })
    }
  }, [initialData, defaultConfigId, form])

  // 暴露 getValues 方法给父组件
  useImperativeHandle(ref, () => ({
    getValues: () => form.getValues()
  }), [form])

  // 通知父组件表单引用 - 简化版本，避免循环
  useEffect(() => {
    if (onFormRef) {
      const formRef = { getValues: () => form.getValues() }
      onFormRef(formRef)
    }
  }, []) // 移除依赖，只在组件挂载时执行一次

  const handleSubmit = (data: ColumnConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as ColumnConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as ColumnConfigCreateDto)
    }
  }

  return (
    <Form {...form}>
        <div className="space-y-4">
          {/* 数据库配置 */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 pb-1 border-b border-gray-200">
              <div className="w-1 h-4 bg-blue-500 rounded-full shrink-0"></div>
              <h3 className="text-sm font-medium text-gray-900">数据库配置</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-x-4 gap-y-3">
              <TextField
                control={form.control}
                name="columnName"
                label="字段名"
                required
                placeholder="请输入数据库字段名"
                disabled={true}
              />
              <SelectField
                control={form.control}
                name="columnType"
                label="字段类型"
                required
                options={COLUMN_TYPE_OPTIONS}
                placeholder="请选择数据库字段类型"
                disabled={true}
              />
              <NumberField
                control={form.control}
                name="columnLength"
                label="长度"
                placeholder="请输入字段长度"
                disabled={true}
              />
              <SelectField
                control={form.control}
                name="isNullable"
                label="可为空"
                required
                options={YES_NO_OPTIONS}
                placeholder="请选择是否可为空"
                disabled={true}
              />
               <SelectField
                control={form.control}
                name="isPrimaryKey"
                label="主键"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否主键"
                disabled={true}
              />
              <TextField
                control={form.control}
                name="columnComment"
                label="注释"
                placeholder="请输入字段注释"
                disabled={true}
                fullWidth={true}
              />
            </div>
          </div>

          {/* Java字段配置 */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 pb-1 border-b border-gray-200">
              <div className="w-1 h-4 bg-green-500 rounded-full shrink-0"></div>
              <h3 className="text-sm font-medium text-gray-900">Java配置</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-x-4 gap-y-3">
              <TextField
                control={form.control}
                name="javaFieldName"
                label="Java字段名"
                required
                placeholder="请输入Java字段名"
                disabled={loading}
              />
              <SelectField
                control={form.control}
                name="javaType"
                label="Java类型"
                required
                options={JAVA_TYPE_OPTIONS}
                placeholder="请选择Java类型"
                disabled={loading}
              />
              <TextField
                control={form.control}
                name="fieldLabel"
                label="显示名称"
                required
                placeholder="请输入字段显示名称"
                disabled={loading}
              />
              <SelectField
                control={form.control}
                name="isIgnored"
                label="@Ignore"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否忽略"
                disabled={loading}                
              />
              <TextField
                control={form.control}
                name="fieldDescription"
                label="描述"
                placeholder="请输入字段描述"
                disabled={loading}
                fullWidth={true}
              />
            </div>
          </div>

          {/* 表单配置 */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 pb-1 border-b border-gray-200">
              <div className="w-1 h-4 bg-purple-500 rounded-full shrink-0"></div>
              <h3 className="text-sm font-medium text-gray-900">表单配置</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-x-4 gap-y-3">
              <SelectField
                control={form.control}
                name="isEditable"
                label="可编辑"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否可编辑"
                disabled={loading}                
              />
              <SelectField
                control={form.control}
                name="isRequired"
                label="必填"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否必填"
                disabled={loading}                
              />
              <TextField
                control={form.control}
                name="columnDefault"
                label="默认值"
                placeholder="请输入默认值"
                disabled={loading}
              />
              <SelectField
                control={form.control}
                name="formType"
                label="表单类型"
                options={FORM_TYPE_OPTIONS}
                placeholder="请选择表单类型"
                disabled={loading}                
              />
              {/* 数据字典编码 - 只在表单类型为select时显示 */}
              {form.watch('formType') === 'select' && (
                <DictCodeField
                  control={form.control}
                  name="dictCode"
                  label="字典编码"
                  placeholder="请选择数据字典编码"
                  disabled={loading}
                  tableName={tableName}
                  fieldName={form.watch('columnName')}
                  fieldLabel={form.watch('fieldLabel')}
                />
              )}
            </div>
          </div>

          {/* 查询配置 */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 pb-1 border-b border-gray-200">
              <div className="w-1 h-4 bg-orange-500 rounded-full shrink-0"></div>
              <h3 className="text-sm font-medium text-gray-900">查询配置</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-x-4 gap-y-3">
              <SelectField
                control={form.control}
                name="isQueryField"
                label="查询字段"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否查询字段"
                disabled={loading}
                
              />
              <SelectField
                control={form.control}
                name="queryType"
                label="查询类型"
                options={QUERY_TYPE_OPTIONS}
                placeholder="请选择查询类型"
                disabled={loading}
              />
            </div>
          </div>

          {/* 列表显示配置 */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 pb-1 border-b border-gray-200">
              <div className="w-1 h-4 bg-red-500 rounded-full shrink-0"></div>
              <h3 className="text-sm font-medium text-gray-900">列表配置</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-x-4 gap-y-3">
              <SelectField
                control={form.control}
                name="isListShow"
                label="列表显示"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否在列表显示"
                disabled={loading}
                
              />
              <SelectField
                control={form.control}
                name="isDefaultShow"
                label="默认显示"
                options={YES_NO_OPTIONS}
                placeholder="请选择默认显示配置"
                disabled={loading}
                
              />
              <NumberField
                control={form.control}
                name="sortOrder"
                label="排序"
                placeholder="请输入排序"
                disabled={loading}
              />
              <NumberField
                control={form.control}
                name="listWidth"
                label="列宽"
                placeholder="请输入列表列宽度"
                disabled={loading}
              />
              <SelectField
                control={form.control}
                name="isSortable"
                label="可排序"
                options={YES_NO_OPTIONS}
                placeholder="请选择是否可排序"
                disabled={loading}                
              />
            </div>
          </div>
        </div>
    </Form>
  )
})