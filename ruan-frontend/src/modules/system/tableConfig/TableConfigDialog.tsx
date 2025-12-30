'use client'

import { useState, useEffect } from 'react'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'
import { useTableStructure } from './tableConfig.hooks'
import { useCreateTableConfig, useUpdateTableConfig } from './tableConfig.hooks'
import { BasicConfigPanel } from './BasicConfigPanel'
import { ColumnConfigPanel } from './ColumnConfigPanel'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto, ColumnInfo } from './tableConfig.types'

interface TableConfigDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  editingConfig: DevTableConfig | null
  selectedTableName: string
  onSuccess: () => void
}

export function TableConfigDialog({ 
  open, 
  onOpenChange, 
  editingConfig, 
  selectedTableName,
  onSuccess 
}: TableConfigDialogProps) {
  const createMutation = useCreateTableConfig()
  const updateMutation = useUpdateTableConfig()
  
  // 获取表结构信息
  const { data: tableStructureResponse, isLoading: structureLoading } = useTableStructure(
    selectedTableName, 
    !!selectedTableName && open
  )
  
  const tableStructure = tableStructureResponse?.data
  
  const [formData, setFormData] = useState({
    tableName: '',
    tableComment: '',
    moduleName: '',
    packageName: 'com.ruanzh',
    className: '',
    functionName: '',
    isTree: false,
    treeNodeField: '',
    treeNameField: '',
    treeCodeField: ''
  })
  const [columnConfigs, setColumnConfigs] = useState<any[]>([])

  // 初始化表单数据
  useEffect(() => {
    if (open && selectedTableName) {
      if (editingConfig) {
        // 编辑现有配置
        setFormData({
          tableName: editingConfig.tableName,
          tableComment: editingConfig.tableComment || '',
          moduleName: editingConfig.moduleName,
          packageName: editingConfig.packageName,
          className: editingConfig.className,
          functionName: editingConfig.functionName,
          isTree: !!(editingConfig.isTreeStructure),
          treeNodeField: editingConfig.parentIdField || '',
          treeNameField: editingConfig.treeNameField || '',
          treeCodeField: editingConfig.treeCodeField || ''
        })
        setColumnConfigs([]) // TODO: 加载字段配置
      } else {
        // 新建配置 - 先设置基本信息
        const className = toPascalCase(selectedTableName)
        const functionName = toDisplayName(selectedTableName)
        
        setFormData({
          tableName: selectedTableName,
          tableComment: '',
          moduleName: '',
          packageName: 'com.ruanzh',
          className,
          functionName,
          isTree: false,
          treeNodeField: '',
          treeNameField: '',
          treeCodeField: ''
        })
        setColumnConfigs([])
      }
    }
  }, [editingConfig, selectedTableName, open])

  // 当表结构加载完成时，初始化字段配置（仅新建时）
  useEffect(() => {
    if (tableStructure && !editingConfig && open) {
      // 更新表注释
      setFormData(prev => ({
        ...prev,
        tableComment: tableStructure.tableComment || prev.tableComment
      }))

      // 初始化字段配置
      const initialColumnConfigs = tableStructure.columns.map((column: ColumnInfo, index: number) => ({
        columnName: column.columnName,
        columnType: column.columnType,
        columnLength: column.columnLength,
        isNullable: column.nullable,
        columnDefault: column.columnDefault,
        columnComment: column.columnComment,
        isPrimaryKey: column.primaryKey,
        javaFieldName: toCamelCase(column.columnName),
        javaType: mapJavaType(column.columnType),
        fieldLabel: column.columnComment || toDisplayName(column.columnName),
        fieldDescription: column.columnComment,
        sortOrder: index + 1,
        formType: getDefaultFormType(column.columnType),
        isRequired: !column.nullable && !column.primaryKey,
        isReadonly: column.primaryKey,
        isQueryField: isCommonQueryField(column.columnName),
        queryType: getDefaultQueryType(column.columnName, column.columnType),
        isListShow: !isSystemField(column.columnName),
        isIgnored: isSystemField(column.columnName)
      }))
      
      setColumnConfigs(initialColumnConfigs)
    }
  }, [tableStructure, editingConfig, open])

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    
    if (!formData.tableName) {
      toast.error('请选择数据表')
      return
    }

    if (!formData.moduleName) {
      toast.error('请输入模块名称')
      return
    }

    try {
      const configData = {
        ...formData,
        isTreeStructure: formData.isTree ? 1 : 0,
        parentIdField: formData.treeNodeField,
        columnConfigs
      }

      if (editingConfig) {
        const updateData = {
          ...configData,
          id: editingConfig.id,
          version: editingConfig.version
        }
        await updateMutation.mutateAsync(updateData as TableConfigUpdateDto)
        toast.success('更新配置成功')
      } else {
        await createMutation.mutateAsync(configData as TableConfigCreateDto)
        toast.success('创建配置成功')
      }
      
      onSuccess()
    } catch (error) {
      toast.error('保存失败：' + (error as Error).message)
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-7xl max-h-[95vh] overflow-hidden flex flex-col">
        <DialogHeader className="flex-shrink-0">
          <DialogTitle>
            {editingConfig ? '编辑表配置' : '新增表配置'} - {selectedTableName}
          </DialogTitle>
          <DialogDescription>
            配置数据表的代码生成参数和字段信息
          </DialogDescription>
        </DialogHeader>

        {structureLoading ? (
          <div className="text-center py-8">
            <div className="text-gray-500">正在加载表结构信息...</div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="flex flex-col flex-1 overflow-hidden">
            <div className="flex flex-col space-y-6 flex-1 overflow-hidden">
              {/* 上半部分：表配置 */}
              <div className="flex-shrink-0">
                <BasicConfigPanel
                  formData={formData}
                  onChange={setFormData}
                  selectedTable={tableStructure}
                />
              </div>

              {/* 下半部分：字段配置列表 */}
              <div className="flex-1 overflow-hidden">
                <div className="h-full overflow-y-auto">
                  <ColumnConfigPanel
                    columns={columnConfigs}
                    onChange={setColumnConfigs}
                  />
                </div>
              </div>
            </div>

            {/* 底部按钮 */}
            <div className="flex justify-end space-x-2 mt-6 pt-4 border-t flex-shrink-0">
              <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
                取消
              </Button>
              <Button type="submit" disabled={createMutation.isPending || updateMutation.isPending}>
                {createMutation.isPending || updateMutation.isPending ? '保存中...' : '保存'}
              </Button>
            </div>
          </form>
        )}
      </DialogContent>
    </Dialog>
  )
}

// 工具函数
function toPascalCase(str: string): string {
  return str.replace(/(^|_)([a-z])/g, (_, __, char) => char.toUpperCase())
}

function toCamelCase(str: string): string {
  const pascal = toPascalCase(str)
  return pascal.charAt(0).toLowerCase() + pascal.slice(1)
}

function toDisplayName(str: string): string {
  return str.replace(/_/g, ' ').replace(/\b\w/g, char => char.toUpperCase())
}

function mapJavaType(columnType: string): string {
  const type = columnType.toLowerCase()
  if (type.includes('int')) return 'Integer'
  if (type.includes('bigint')) return 'Long'
  if (type.includes('decimal') || type.includes('numeric')) return 'BigDecimal'
  if (type.includes('float') || type.includes('double')) return 'Double'
  if (type.includes('datetime') || type.includes('timestamp')) return 'LocalDateTime'
  if (type.includes('date')) return 'LocalDate'
  if (type.includes('time')) return 'LocalTime'
  if (type.includes('text') || type.includes('longtext')) return 'String'
  if (type.includes('tinyint') && type.includes('(1)')) return 'Boolean'
  return 'String'
}

function getDefaultFormType(columnType: string): string {
  const type = columnType.toLowerCase()
  if (type.includes('text') || type.includes('longtext')) return 'textarea'
  if (type.includes('datetime') || type.includes('timestamp')) return 'datetime'
  if (type.includes('date')) return 'date'
  if (type.includes('time')) return 'time'
  if (type.includes('int') || type.includes('decimal')) return 'number'
  if (type.includes('tinyint') && type.includes('(1)')) return 'switch'
  return 'input'
}

function isCommonQueryField(columnName: string): boolean {
  const queryFields = ['name', 'title', 'code', 'status', 'type', 'category']
  return queryFields.some(field => columnName.toLowerCase().includes(field))
}

function getDefaultQueryType(columnName: string, columnType: string): string {
  if (columnName.toLowerCase().includes('name') || columnName.toLowerCase().includes('title')) {
    return 'like'
  }
  if (columnType.toLowerCase().includes('datetime') || columnType.toLowerCase().includes('date')) {
    return 'between'
  }
  return 'eq'
}

function isSystemField(columnName: string): boolean {
  const systemFields = ['id', 'created', 'created_by', 'updated', 'updated_by', 'version']
  return systemFields.includes(columnName.toLowerCase())
}