'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useEffect } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, DictSelectField } from '@/modules/commons/components/FormField'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'

// 表单验证Schema
const tableConfigSchema = z.object({
  tableName: z.string().max(100, '表名长度不能超过100个字符').min(1, '表名不能为空'),
  tableComment: z.string().max(500, '表注释长度不能超过500个字符').optional(),
  moduleName: z.string().max(50, '模块名称长度不能超过50个字符').min(1, '模块名称不能为空'),
  packageName: z.string().max(200, '包名长度不能超过200个字符').min(1, '包名不能为空'),
  className: z.string().max(100, '类名长度不能超过100个字符').min(1, '类名不能为空'),
  functionName: z.string().max(100, '功能名称长度不能超过100个字符').min(1, '功能名称不能为空'),
  isTreeStructure: z.number().optional(),
  genEntity: z.number().optional(),
  genController: z.number().optional(),
  genService: z.number().optional(),
  genMapper: z.number().optional(),
  genDto: z.number().optional(),
  genVo: z.number().optional(),
  genFrontend: z.number().optional(),
  parentIdField: z.string().max(100, '父ID字段名长度不能超过100个字符').optional(),
  treeNameField: z.string().max(100, '树节点名称字段长度不能超过100个字符').optional(),
  treeCodeField: z.string().max(100, '树节点编码字段长度不能超过100个字符').optional(),
  treeSortField: z.string().max(100, '树节点排序字段长度不能超过100个字符').optional(),
  treeLevelField: z.string().max(100, '树层级字段长度不能超过100个字符').optional(),
  treePathField: z.string().max(100, '树路径字段长度不能超过100个字符').optional(),
  configStatus: z.number().optional(),
})

type TableConfigFormData = z.infer<typeof tableConfigSchema>

interface TableConfigFormProps {
  initialData?: DevTableConfig
  onSubmit: (data: TableConfigCreateDto | TableConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
  defaultTableName?: string
  onFormChange?: () => void
  compact?: boolean // 紧凑模式，减少内边距和间距
}

export function TableConfigForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false,
  defaultTableName,
  onFormChange,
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
      isTreeStructure: initialData?.isTreeStructure || 0,
      genEntity: initialData?.genEntity || 1,
      genController: initialData?.genController || 1,
      genService: initialData?.genService || 1,
      genMapper: initialData?.genMapper || 1,
      genDto: initialData?.genDto || 1,
      genVo: initialData?.genVo || 1,
      genFrontend: initialData?.genFrontend || 1,
      parentIdField: initialData?.parentIdField || '',
      treeNameField: initialData?.treeNameField || '',
      treeCodeField: initialData?.treeCodeField || '',
      treeSortField: initialData?.treeSortField || '',
      treeLevelField: initialData?.treeLevelField || '',
      treePathField: initialData?.treePathField || '',
      configStatus: initialData?.configStatus || 1,
    },
  })

  // 监听表单变化
  const { watch } = form
  const watchedValues = watch()
  const isTreeStructure = watch('isTreeStructure') === 1 // 监听是否为树形结构
  
  useEffect(() => {
    if (onFormChange) {
      onFormChange()
    }
  }, [watchedValues, onFormChange])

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
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-blue-500 rounded-full"></div>
            <h3 className={compact ? "text-base font-semibold text-gray-900" : "text-lg font-semibold text-gray-900"}>基础信息</h3>
          </div>
          <div className={compact ? "grid grid-cols-1 md:grid-cols-4 gap-4" : "grid grid-cols-1 md:grid-cols-3 gap-6"}>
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
              name="isTreeStructure"
              label="是否树形结构"
              dictCode="YES_NO" // 是否类型字典
              valueType="number"
              placeholder="请选择是否树形结构"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="configStatus"
              label="配置状态"
              dictCode="ENABLE_STATUS" // 启用状态字典
              valueType="number"
              placeholder="请选择配置状态"
              disabled={loading}
            />
          </div>
        </div>

        {/* 代码生成配置 */}
        <div className={compact ? "space-y-3" : "space-y-4"}>
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-green-500 rounded-full"></div>
            <h3 className={compact ? "text-base font-semibold text-gray-900" : "text-lg font-semibold text-gray-900"}>代码生成配置</h3>
          </div>
          <div className={compact ? "grid grid-cols-4 md:grid-cols-7 gap-4" : "grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-6"}>
            <DictSelectField
              control={form.control}
              name="genEntity"
              label="生成实体类"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="genController"
              label="生成控制器"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="genService"
              label="生成服务层"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="genMapper"
              label="生成Mapper"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="genDto"
              label="生成DTO"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="genVo"
              label="生成VO"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="genFrontend"
              label="生成前端代码"
              dictCode="YES_NO"
              valueType="number"
              placeholder="是否生成"
              disabled={loading}
            />
          </div>
        </div>

        {/* 树形结构配置 - 只有选择了树形结构才显示 */}
        {isTreeStructure && (
          <div className={compact ? "space-y-3" : "space-y-4"}>
            <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
              <div className="w-1 h-6 bg-orange-500 rounded-full"></div>
              <h3 className={compact ? "text-base font-semibold text-gray-900" : "text-lg font-semibold text-gray-900"}>树形结构配置</h3>
              <span className="text-xs text-gray-500 bg-orange-50 px-2 py-1 rounded">仅树形结构需要配置</span>
            </div>
            <div className={compact ? "grid grid-cols-1 md:grid-cols-3 gap-4" : "grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6"}>
              <TextField
                control={form.control}
                name="parentIdField"
                label="父ID字段名"
                placeholder="如：parent_id"
                disabled={loading}
              />
              <TextField
                control={form.control}
                name="treeNameField"
                label="树节点名称字段"
                placeholder="如：name"
                disabled={loading}
              />
              <TextField
                control={form.control}
                name="treeCodeField"
                label="树节点编码字段"
                placeholder="如：code"
                disabled={loading}
              />
              <TextField
                control={form.control}
                name="treeSortField"
                label="树节点排序字段"
                placeholder="如：sort_order"
                disabled={loading}
              />
              <TextField
                control={form.control}
                name="treeLevelField"
                label="树层级字段"
                placeholder="如：level"
                disabled={loading}
              />
              <TextField
                control={form.control}
                name="treePathField"
                label="树路径字段"
                placeholder="如：path"
                disabled={loading}
              />
            </div>
          </div>
        )}

        <div className={compact ? "flex justify-end gap-2 pt-4 border-t border-gray-200" : "flex justify-end gap-3 pt-6 border-t border-gray-200"}>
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