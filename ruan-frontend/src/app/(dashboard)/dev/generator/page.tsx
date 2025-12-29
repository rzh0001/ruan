'use client'

import { useState } from 'react'
import { ColumnConfigPanel } from '@/modules/dev/generator/components/ColumnConfigPanel'
import type { CodeGenFieldConfig } from '@/modules/dev/generator/types'

// 模拟数据
const mockFieldConfigs: CodeGenFieldConfig[] = [
  {
    id: 1,
    configId: 1,
    columnName: 'id',
    columnType: 'BIGINT',
    columnLength: undefined,
    isNullable: 0,
    columnDefault: undefined,
    columnComment: '主键ID',
    isPrimaryKey: 1,
    javaFieldName: 'id',
    javaType: 'Long',
    fieldLabel: 'ID',
    fieldDescription: '主键标识',
    sortOrder: 1,
    formType: 'input',
    isRequired: 1,
    isReadonly: 1,
    placeholder: '',
    minLength: undefined,
    maxLength: undefined,
    minValue: undefined,
    maxValue: undefined,
    regexPattern: '',
    validationMessage: '',
    isQueryField: 0,
    queryType: 'eq',
    isListShow: 1,
    listWidth: 80,
    isSortable: 1,
    dictCode: '',
    customOptions: '',
    optionsApiUrl: '',
    optionLabelField: '',
    optionValueField: '',
    created: '2024-01-01 00:00:00',
    createdBy: 1,
    updated: '2024-01-01 00:00:00',
    updatedBy: 1,
    version: 0,
  },
  {
    id: 2,
    configId: 1,
    columnName: 'name',
    columnType: 'VARCHAR',
    columnLength: 100,
    isNullable: 0,
    columnDefault: undefined,
    columnComment: '名称',
    isPrimaryKey: 0,
    javaFieldName: 'name',
    javaType: 'String',
    fieldLabel: '名称',
    fieldDescription: '实体名称',
    sortOrder: 2,
    formType: 'input',
    isRequired: 1,
    isReadonly: 0,
    placeholder: '请输入名称',
    minLength: 1,
    maxLength: 100,
    minValue: undefined,
    maxValue: undefined,
    regexPattern: '',
    validationMessage: '',
    isQueryField: 1,
    queryType: 'like',
    isListShow: 1,
    listWidth: 150,
    isSortable: 1,
    dictCode: '',
    customOptions: '',
    optionsApiUrl: '',
    optionLabelField: '',
    optionValueField: '',
    created: '2024-01-01 00:00:00',
    createdBy: 1,
    updated: '2024-01-01 00:00:00',
    updatedBy: 1,
    version: 0,
  },
  {
    id: 3,
    configId: 1,
    columnName: 'status',
    columnType: 'TINYINT',
    columnLength: 1,
    isNullable: 0,
    columnDefault: '1',
    columnComment: '状态',
    isPrimaryKey: 0,
    javaFieldName: 'status',
    javaType: 'Integer',
    fieldLabel: '状态',
    fieldDescription: '启用状态',
    sortOrder: 3,
    formType: 'select',
    isRequired: 1,
    isReadonly: 0,
    placeholder: '请选择状态',
    minLength: undefined,
    maxLength: undefined,
    minValue: undefined,
    maxValue: undefined,
    regexPattern: '',
    validationMessage: '',
    isQueryField: 1,
    queryType: 'eq',
    isListShow: 1,
    listWidth: 100,
    isSortable: 0,
    dictCode: 'sys_status',
    customOptions: '',
    optionsApiUrl: '',
    optionLabelField: '',
    optionValueField: '',
    created: '2024-01-01 00:00:00',
    createdBy: 1,
    updated: '2024-01-01 00:00:00',
    updatedBy: 1,
    version: 0,
  },
]

export default function GeneratorTestPage() {
  const [fieldConfigs, setFieldConfigs] = useState<CodeGenFieldConfig[]>(mockFieldConfigs)

  const handleFieldUpdate = (fieldId: number, updates: Partial<CodeGenFieldConfig>) => {
    setFieldConfigs(prev => 
      prev.map(field => 
        field.id === fieldId 
          ? { ...field, ...updates }
          : field
      )
    )
    console.log('Field updated:', fieldId, updates)
  }

  return (
    <div className="container mx-auto p-6">
      <div className="mb-6">
        <h1 className="text-3xl font-bold">代码生成器测试页面</h1>
        <p className="text-gray-600 mt-2">测试字段配置面板组件</p>
      </div>

      <ColumnConfigPanel
        fieldConfigs={fieldConfigs}
        onUpdate={handleFieldUpdate}
      />
    </div>
  )
}