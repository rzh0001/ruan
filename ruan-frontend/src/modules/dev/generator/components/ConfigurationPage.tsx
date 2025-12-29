'use client'

import React, { useState, useEffect, useCallback } from 'react'
import { Card, CardContent } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Badge } from '@/components/ui/badge'
import { 
  Database, 
  Settings, 
  FileText, 
  Code, 
  Play, 
  Save,
  AlertCircle,
  CheckCircle,
  RefreshCw
} from 'lucide-react'
import { toast } from 'sonner'

import { TableSelector } from './TableSelector'
import { BasicConfigPanel } from './BasicConfigPanel'
import { ColumnConfigPanel } from './ColumnConfigPanel'
import { CodePreview } from './CodePreview'
import { GenerationPanel } from './GenerationPanel'
import { Loading } from '@/modules/commons/components/Loading'
import { useTables } from '../hooks/useDatabase'
import { 
  useTableConfig, 
  useCreateTableConfig, 
  useSaveConfig,
  useUpdateConfig,
  useGenerateCode
} from '../hooks/useGenerator'

import type { 
  CodeGenConfig, 
  CodeGenFieldConfig, 
  CodeGenConfigUpdateDto,
  CodeGenFieldConfigUpdateDto
} from '../types'

/**
 * 代码生成器主配置页面
 * 提供完整的代码生成配置功能，包括表选择、基础配置、字段配置等
 */
export function ConfigurationPage() {
  // 状态管理
  const [selectedTable, setSelectedTable] = useState<string>('')
  const [activeTab, setActiveTab] = useState('basic')
  const [hasUnsavedChanges, setHasUnsavedChanges] = useState(false)
  const [config, setConfig] = useState<CodeGenConfig | null>(null)
  const [fieldConfigs, setFieldConfigs] = useState<CodeGenFieldConfig[]>([])

  // API Hooks
  const { data: tables, isLoading: tablesLoading, refetch: refetchTables } = useTables()
  const { 
    data: tableConfigData, 
    isLoading: configLoading, 
    error: configError 
  } = useTableConfig(selectedTable, !!selectedTable)
  
  const createTableConfigMutation = useCreateTableConfig()
  const updateConfigMutation = useUpdateConfig()
  const saveConfigMutation = useSaveConfig()
  const generateCodeMutation = useGenerateCode()

  // 创建表配置
  const handleCreateTableConfig = useCallback(async (tableName: string) => {
    try {
      const response = await createTableConfigMutation.mutateAsync(tableName)
      const result = response.data || response
      setConfig(result.config)
      setFieldConfigs(result.fieldConfigs)
      setHasUnsavedChanges(false)
      toast.success('已为表创建默认配置')
    } catch (error) {
      console.error('创建表配置失败:', error)
      toast.error('创建表配置失败')
    }
  }, [createTableConfigMutation])

  // 保存配置
  const handleSave = useCallback(async (configToSave?: CodeGenConfig, fieldConfigsToSave?: CodeGenFieldConfig[]) => {
    const currentConfig = configToSave || config
    const currentFieldConfigs = fieldConfigsToSave || fieldConfigs

    if (!currentConfig) {
      toast.error('没有可保存的配置')
      return
    }

    try {
      // 转换为更新DTO格式
      const configUpdateDto: CodeGenConfigUpdateDto = {
        id: currentConfig.id,
        tableName: currentConfig.tableName,
        tableComment: currentConfig.tableComment,
        moduleName: currentConfig.moduleName,
        packageName: currentConfig.packageName,
        className: currentConfig.className,
        functionName: currentConfig.functionName,
        author: currentConfig.author,
        genEntity: currentConfig.genEntity,
        genController: currentConfig.genController,
        genService: currentConfig.genService,
        genMapper: currentConfig.genMapper,
        genDto: currentConfig.genDto,
        genVo: currentConfig.genVo,
        genFrontend: currentConfig.genFrontend,
        backendPath: currentConfig.backendPath,
        frontendPath: currentConfig.frontendPath,
        isTreeStructure: currentConfig.isTreeStructure,
        parentIdField: currentConfig.parentIdField,
        treeNameField: currentConfig.treeNameField,
        treeCodeField: currentConfig.treeCodeField,
        treeSortField: currentConfig.treeSortField,
        treeLevelField: currentConfig.treeLevelField,
        treePathField: currentConfig.treePathField,
        configStatus: currentConfig.configStatus,
        version: currentConfig.version,
      }

      const fieldConfigUpdateDtos: CodeGenFieldConfigUpdateDto[] = currentFieldConfigs.map(field => ({
        id: field.id,
        configId: field.configId,
        fieldLabel: field.fieldLabel,
        fieldDescription: field.fieldDescription,
        sortOrder: field.sortOrder,
        formType: field.formType,
        isRequired: field.isRequired,
        isReadonly: field.isReadonly,
        placeholder: field.placeholder,
        minLength: field.minLength,
        maxLength: field.maxLength,
        minValue: field.minValue,
        maxValue: field.maxValue,
        regexPattern: field.regexPattern,
        validationMessage: field.validationMessage,
        isQueryField: field.isQueryField,
        queryType: field.queryType,
        isListShow: field.isListShow,
        listWidth: field.listWidth,
        isSortable: field.isSortable,
        dictCode: field.dictCode,
        customOptions: field.customOptions,
        optionsApiUrl: field.optionsApiUrl,
        optionLabelField: field.optionLabelField,
        optionValueField: field.optionValueField,
        version: field.version,
      }))

      await saveConfigMutation.mutateAsync({
        config: configUpdateDto,
        fieldConfigs: fieldConfigUpdateDtos,
      })

      setHasUnsavedChanges(false)
    } catch (error) {
      console.error('保存配置失败:', error)
      // toast已在hook中处理
    }
  }, [config, fieldConfigs, saveConfigMutation])

  // 防抖保存函数
  const debouncedSave = React.useMemo(() => {
    let timeoutId: NodeJS.Timeout
    return (config: CodeGenConfig, fieldConfigs: CodeGenFieldConfig[]) => {
      clearTimeout(timeoutId)
      timeoutId = setTimeout(() => {
        handleSave(config, fieldConfigs)
      }, 1000) // 1秒后自动保存
    }
  }, [handleSave])

  // 当选择表时，加载或创建配置
  useEffect(() => {
    if (!selectedTable) {
      setConfig(null)
      setFieldConfigs([])
      return
    }

    if (tableConfigData) {
      const data = tableConfigData.data || tableConfigData
      setConfig(data.config)
      setFieldConfigs(data.fieldConfigs)
      setHasUnsavedChanges(false)
    } else if (configError && !configLoading) {
      // 如果配置不存在，创建默认配置
      handleCreateTableConfig(selectedTable)
    }
  }, [selectedTable, tableConfigData, configError, configLoading, handleCreateTableConfig])

  // 处理表选择
  const handleTableSelect = (tableName: string) => {
    if (hasUnsavedChanges) {
      if (!confirm('当前有未保存的更改，确定要切换表吗？')) {
        return
      }
    }
    setSelectedTable(tableName)
    setActiveTab('basic') // 切换表时回到基础配置页
  }

  // 处理基础配置更新
  const handleConfigUpdate = (updates: Partial<CodeGenConfigUpdateDto>) => {
    if (!config) return

    const updatedConfig = { ...config, ...updates }
    setConfig(updatedConfig)
    setHasUnsavedChanges(true)

    // 自动保存（防抖）
    debouncedSave(updatedConfig, fieldConfigs)
  }

  // 处理字段配置更新
  const handleFieldConfigUpdate = (fieldId: number, updates: Partial<CodeGenFieldConfig>) => {
    const updatedFieldConfigs = fieldConfigs.map(field =>
      field.id === fieldId ? { ...field, ...updates } : field
    )
    setFieldConfigs(updatedFieldConfigs)
    setHasUnsavedChanges(true)

    // 自动保存（防抖）
    if (config) {
      debouncedSave(config, updatedFieldConfigs)
    }
  }

  // 手动保存
  const handleManualSave = () => {
    handleSave()
  }

  // 刷新表列表
  const handleRefreshTables = () => {
    refetchTables()
  }

  // 获取配置状态
  const getConfigStatus = () => {
    if (!config) return null
    
    if (hasUnsavedChanges) {
      return {
        icon: <AlertCircle className="h-4 w-4" />,
        text: '有未保存的更改',
        color: 'text-orange-600',
        bgColor: 'bg-orange-100'
      }
    }

    if (config.configStatus === 1) {
      return {
        icon: <CheckCircle className="h-4 w-4" />,
        text: '配置已完成',
        color: 'text-green-600',
        bgColor: 'bg-green-100'
      }
    }

    return {
      icon: <FileText className="h-4 w-4" />,
      text: '草稿状态',
      color: 'text-gray-600',
      bgColor: 'bg-gray-100'
    }
  }

  const configStatus = getConfigStatus()

  return (
    <div className="container mx-auto p-6">
      {/* 页面标题 */}
      <div className="mb-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold">代码生成器配置</h1>
            <p className="text-gray-600 mt-2">选择数据库表并配置代码生成规则</p>
          </div>
          
          {/* 状态和操作按钮 */}
          <div className="flex items-center space-x-4">
            {configStatus && (
              <Badge 
                variant="secondary" 
                className={`${configStatus.color} ${configStatus.bgColor}`}
              >
                {configStatus.icon}
                <span className="ml-1">{configStatus.text}</span>
              </Badge>
            )}
            
            {config && (
              <Button
                onClick={handleManualSave}
                disabled={saveConfigMutation.isPending || !hasUnsavedChanges}
                size="sm"
              >
                <Save className="h-4 w-4 mr-2" />
                {saveConfigMutation.isPending ? '保存中...' : '保存配置'}
              </Button>
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
        {/* 左侧：表选择 */}
        <div className="lg:col-span-1">
          <TableSelector
            tables={((tables as any)?.data || tables || []) as any[]}
            selectedTable={selectedTable}
            onTableSelect={handleTableSelect}
            loading={tablesLoading}
            onRefresh={handleRefreshTables}
          />
        </div>

        {/* 右侧：配置面板 */}
        <div className="lg:col-span-3">
          {!selectedTable ? (
            <Card>
              <CardContent className="flex flex-col items-center justify-center py-12">
                <Database className="h-16 w-16 text-gray-400 mb-4" />
                <h3 className="text-lg font-medium text-gray-900 mb-2">选择数据表</h3>
                <p className="text-gray-500 text-center">
                  请从左侧选择一个数据表开始配置代码生成规则
                </p>
              </CardContent>
            </Card>
          ) : configLoading || createTableConfigMutation.isPending ? (
            <Card>
              <CardContent className="flex flex-col items-center justify-center py-12">
                <Loading />
                <p className="text-gray-500 mt-4">
                  {createTableConfigMutation.isPending ? '正在创建配置...' : '正在加载配置...'}
                </p>
              </CardContent>
            </Card>
          ) : config ? (
            <Tabs value={activeTab} onValueChange={setActiveTab}>
              <TabsList className="grid w-full grid-cols-4">
                <TabsTrigger value="basic" className="flex items-center">
                  <Settings className="h-4 w-4 mr-2" />
                  基础配置
                </TabsTrigger>
                <TabsTrigger value="fields" className="flex items-center">
                  <FileText className="h-4 w-4 mr-2" />
                  字段配置
                </TabsTrigger>
                <TabsTrigger value="preview" className="flex items-center">
                  <Code className="h-4 w-4 mr-2" />
                  代码预览
                </TabsTrigger>
                <TabsTrigger value="generate" className="flex items-center">
                  <Play className="h-4 w-4 mr-2" />
                  生成代码
                </TabsTrigger>
              </TabsList>

              <TabsContent value="basic" className="mt-6">
                <BasicConfigPanel
                  config={config}
                  onUpdate={handleConfigUpdate}
                  loading={updateConfigMutation.isPending}
                />
              </TabsContent>

              <TabsContent value="fields" className="mt-6">
                <ColumnConfigPanel
                  fieldConfigs={fieldConfigs}
                  onUpdate={handleFieldConfigUpdate}
                />
              </TabsContent>

              <TabsContent value="preview" className="mt-6">
                <CodePreview
                  config={config}
                  fieldConfigs={fieldConfigs}
                />
              </TabsContent>

              <TabsContent value="generate" className="mt-6">
                <GenerationPanel
                  config={config}
                  onGenerate={(options) => {
                    console.log('生成选项:', options)
                  }}
                  loading={generateCodeMutation.isPending}
                />
              </TabsContent>
            </Tabs>
          ) : (
            <Card>
              <CardContent className="flex flex-col items-center justify-center py-12">
                <AlertCircle className="h-16 w-16 text-red-400 mb-4" />
                <h3 className="text-lg font-medium text-gray-900 mb-2">加载配置失败</h3>
                <p className="text-gray-500 text-center mb-4">
                  无法加载表 &quot;{selectedTable}&quot; 的配置信息
                </p>
                <Button
                  onClick={() => handleCreateTableConfig(selectedTable)}
                  disabled={createTableConfigMutation.isPending}
                >
                  <RefreshCw className="h-4 w-4 mr-2" />
                  重新创建配置
                </Button>
              </CardContent>
            </Card>
          )}
        </div>
      </div>
    </div>
  )
}