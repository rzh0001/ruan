'use client'

import { useState, useCallback } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import { Progress } from '@/components/ui/progress'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { ScrollArea } from '@/components/ui/scroll-area'
import { 
  Download, 
  Play, 
  Settings, 
  FileText, 
  Code, 
  Database,
  Globe,
  CheckCircle,
  XCircle,
  Clock,
  AlertCircle,
  Loader2
} from 'lucide-react'
import { toast } from 'sonner'
import dynamic from 'next/dynamic'

import { generationApi } from './generation.api'
import type {
  GenerationOptions,
  GenerationResult,
  GenerationProgress,
  GeneratedFile,
  BatchGenerationResult,
} from './types'
import {
  DEFAULT_GENERATION_OPTIONS,
  BACKEND_ONLY_OPTIONS,
  FRONTEND_ONLY_OPTIONS,
  ALL_CODE_OPTIONS,
} from './types'

// 动态导入Monaco Editor以避免SSR问题
const MonacoEditor = dynamic(() => import('@monaco-editor/react'), {
  ssr: false,
  loading: () => <div className="h-full flex items-center justify-center">加载编辑器中...</div>
})

interface GenerationPanelProps {
  /** 表配置ID */
  configId?: number
  /** 表配置ID列表（批量生成） */
  configIds?: number[]
  /** 表名 */
  tableName?: string
  /** 模块名 */
  moduleName?: string
  /** 是否批量模式 */
  batchMode?: boolean
  /** 生成完成回调 */
  onGenerationComplete?: (result: GenerationResult | BatchGenerationResult) => void
}

export function GenerationPanel({
  configId,
  configIds = [],
  tableName,
  moduleName,
  batchMode = false,
  onGenerationComplete,
}: GenerationPanelProps) {
  const [options, setOptions] = useState<GenerationOptions>(DEFAULT_GENERATION_OPTIONS)
  const [generating, setGenerating] = useState(false)
  const [progress, setProgress] = useState<GenerationProgress | null>(null)
  const [result, setResult] = useState<GenerationResult | BatchGenerationResult | null>(null)
  const [previewData, setPreviewData] = useState<Record<string, string> | null>(null)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [activeTab, setActiveTab] = useState('options')

  // 更新生成选项
  const updateOption = useCallback((key: keyof GenerationOptions, value: boolean | string) => {
    setOptions(prev => ({ ...prev, [key]: value }))
  }, [])

  // 应用预设选项
  const applyPreset = useCallback((preset: GenerationOptions) => {
    setOptions(preset)
    toast.success('已应用预设选项')
  }, [])

  // 预览代码
  const handlePreview = useCallback(async () => {
    if (!configId) {
      toast.error('请先选择要预览的表配置')
      return
    }

    try {
      setPreviewLoading(true)
      const response = await generationApi.previewCode(configId, options)
      setPreviewData(response.data)
      setActiveTab('preview')
      toast.success('代码预览生成成功')
    } catch (error) {
      console.error('预览代码失败:', error)
      toast.error('预览代码失败')
    } finally {
      setPreviewLoading(false)
    }
  }, [configId, options])

  // 生成代码
  const handleGenerate = useCallback(async () => {
    if (!batchMode && !configId) {
      toast.error('请先选择要生成的表配置')
      return
    }

    if (batchMode && configIds.length === 0) {
      toast.error('请先选择要生成的表配置')
      return
    }

    try {
      setGenerating(true)
      setProgress({
        currentTable: batchMode ? '准备中...' : tableName || '未知表',
        completedCount: 0,
        totalCount: batchMode ? configIds.length : 1,
        percentage: 0,
        status: 'preparing',
        message: '正在准备生成代码...',
      })

      let generationResult: GenerationResult | BatchGenerationResult

      if (batchMode) {
        // 批量生成
        setProgress(prev => prev ? { ...prev, status: 'generating', message: '正在批量生成代码...' } : null)
        
        const response = await generationApi.batchGenerate({
          configIds,
          options,
        })
        generationResult = response.data
      } else {
        // 单个生成
        setProgress(prev => prev ? { ...prev, status: 'generating', message: `正在生成 ${tableName} 的代码...` } : null)
        
        const response = await generationApi.generateCode(configId!, options)
        generationResult = response.data
      }

      setProgress(prev => prev ? {
        ...prev,
        completedCount: prev.totalCount,
        percentage: 100,
        status: generationResult.success ? 'completed' : 'failed',
        message: generationResult.message,
      } : null)

      setResult(generationResult)
      setActiveTab('result')

      if (generationResult.success) {
        toast.success(generationResult.message)
      } else {
        toast.error(generationResult.message)
      }

      onGenerationComplete?.(generationResult)

    } catch (error) {
      console.error('生成代码失败:', error)
      setProgress(prev => prev ? {
        ...prev,
        status: 'failed',
        message: '生成代码失败',
      } : null)
      toast.error('生成代码失败')
    } finally {
      setGenerating(false)
    }
  }, [batchMode, configId, configIds, tableName, options, onGenerationComplete])

  // 下载代码
  const handleDownload = useCallback(async () => {
    if (!batchMode && !configId) {
      toast.error('请先选择要下载的表配置')
      return
    }

    if (batchMode && configIds.length === 0) {
      toast.error('请先选择要下载的表配置')
      return
    }

    try {
      let response: { data: Blob }

      if (batchMode) {
        response = await generationApi.batchDownload({
          configIds,
          options,
        })
      } else {
        response = await generationApi.downloadCode(configId!, options)
      }

      // 创建下载链接
      const url = window.URL.createObjectURL(response.data)
      const link = document.createElement('a')
      link.href = url
      link.download = batchMode 
        ? `batch-generated-code-${Date.now()}.zip`
        : `${tableName || 'generated'}-code-${Date.now()}.zip`
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)

      toast.success('代码下载成功')
    } catch (error) {
      console.error('下载代码失败:', error)
      toast.error('下载代码失败')
    }
  }, [batchMode, configId, configIds, tableName, options])

  return (
    <div className="space-y-6">
      {/* 头部信息 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center space-x-2">
            <Code className="h-5 w-5" />
            <span>代码生成</span>
            {batchMode && (
              <Badge variant="secondary">批量模式</Badge>
            )}
          </CardTitle>
          <CardDescription>
            {batchMode 
              ? `批量生成 ${configIds.length} 个表的代码`
              : `为表 ${tableName || '未知'} 生成代码`
            }
          </CardDescription>
        </CardHeader>
      </Card>

      {/* 主要内容 */}
      <Tabs value={activeTab} onValueChange={setActiveTab}>
        <TabsList className="grid w-full grid-cols-3">
          <TabsTrigger value="options" className="flex items-center space-x-2">
            <Settings className="h-4 w-4" />
            <span>生成选项</span>
          </TabsTrigger>
          <TabsTrigger 
            value="preview" 
            className="flex items-center space-x-2"
            disabled={batchMode}
          >
            <FileText className="h-4 w-4" />
            <span>代码预览</span>
          </TabsTrigger>
          <TabsTrigger value="result" className="flex items-center space-x-2">
            <CheckCircle className="h-4 w-4" />
            <span>生成结果</span>
          </TabsTrigger>
        </TabsList>

        {/* 生成选项 */}
        <TabsContent value="options" className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>快速预设</CardTitle>
              <CardDescription>选择常用的生成选项组合</CardDescription>
            </CardHeader>
            <CardContent>
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                <Button
                  variant="outline"
                  onClick={() => applyPreset(DEFAULT_GENERATION_OPTIONS)}
                  className="h-auto p-4 flex flex-col items-center space-y-2"
                >
                  <Settings className="h-6 w-6" />
                  <span className="text-sm">默认选项</span>
                </Button>
                
                <Button
                  variant="outline"
                  onClick={() => applyPreset(BACKEND_ONLY_OPTIONS)}
                  className="h-auto p-4 flex flex-col items-center space-y-2"
                >
                  <Database className="h-6 w-6" />
                  <span className="text-sm">仅后端</span>
                </Button>
                
                <Button
                  variant="outline"
                  onClick={() => applyPreset(FRONTEND_ONLY_OPTIONS)}
                  className="h-auto p-4 flex flex-col items-center space-y-2"
                >
                  <Globe className="h-6 w-6" />
                  <span className="text-sm">仅前端</span>
                </Button>
                
                <Button
                  variant="outline"
                  onClick={() => applyPreset(ALL_CODE_OPTIONS)}
                  className="h-auto p-4 flex flex-col items-center space-y-2"
                >
                  <Code className="h-6 w-6" />
                  <span className="text-sm">全部代码</span>
                </Button>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>后端代码选项</CardTitle>
              <CardDescription>选择要生成的后端代码类型</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div className="flex items-center justify-between">
                  <Label htmlFor="genEntity" className="flex items-center space-x-2">
                    <span>实体类 (Entity)</span>
                  </Label>
                  <Switch
                    id="genEntity"
                    checked={options.genEntity}
                    onCheckedChange={(checked) => updateOption('genEntity', checked)}
                  />
                </div>

                <div className="flex items-center justify-between">
                  <Label htmlFor="genController" className="flex items-center space-x-2">
                    <span>控制器 (Controller)</span>
                  </Label>
                  <Switch
                    id="genController"
                    checked={options.genController}
                    onCheckedChange={(checked) => updateOption('genController', checked)}
                  />
                </div>

                <div className="flex items-center justify-between">
                  <Label htmlFor="genService" className="flex items-center space-x-2">
                    <span>服务层 (Service)</span>
                  </Label>
                  <Switch
                    id="genService"
                    checked={options.genService}
                    onCheckedChange={(checked) => updateOption('genService', checked)}
                  />
                </div>

                <div className="flex items-center justify-between">
                  <Label htmlFor="genMapper" className="flex items-center space-x-2">
                    <span>数据访问层 (Mapper)</span>
                  </Label>
                  <Switch
                    id="genMapper"
                    checked={options.genMapper}
                    onCheckedChange={(checked) => updateOption('genMapper', checked)}
                  />
                </div>

                <div className="flex items-center justify-between">
                  <Label htmlFor="genDto" className="flex items-center space-x-2">
                    <span>数据传输对象 (DTO)</span>
                  </Label>
                  <Switch
                    id="genDto"
                    checked={options.genDto}
                    onCheckedChange={(checked) => updateOption('genDto', checked)}
                  />
                </div>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>前端代码选项</CardTitle>
              <CardDescription>选择是否生成前端代码</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="flex items-center justify-between">
                <Label htmlFor="genFrontend" className="flex items-center space-x-2">
                  <span>前端代码 (React + TypeScript)</span>
                </Label>
                <Switch
                  id="genFrontend"
                  checked={options.genFrontend}
                  onCheckedChange={(checked) => updateOption('genFrontend', checked)}
                />
              </div>
              
              {options.genFrontend && (
                <Alert>
                  <AlertCircle className="h-4 w-4" />
                  <AlertDescription>
                    前端代码包括：类型定义、API服务、表单组件、列表组件、页面组件和自定义Hooks
                  </AlertDescription>
                </Alert>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>其他选项</CardTitle>
              <CardDescription>其他生成配置选项</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="flex items-center justify-between">
                <Label htmlFor="overwrite" className="flex items-center space-x-2">
                  <span>覆盖已存在的文件</span>
                </Label>
                <Switch
                  id="overwrite"
                  checked={options.overwrite}
                  onCheckedChange={(checked) => updateOption('overwrite', checked)}
                />
              </div>
              
              {options.overwrite && (
                <Alert>
                  <AlertCircle className="h-4 w-4" />
                  <AlertDescription>
                    警告：启用此选项将覆盖已存在的文件，请确保已备份重要代码
                  </AlertDescription>
                </Alert>
              )}
            </CardContent>
          </Card>

          {/* 操作按钮 */}
          <div className="flex justify-end space-x-2">
            <Button
              variant="outline"
              onClick={handleDownload}
              disabled={generating || (!batchMode && !configId) || (batchMode && configIds.length === 0)}
            >
              <Download className="h-4 w-4 mr-2" />
              下载代码
            </Button>

            <Button
              variant="outline"
              onClick={handlePreview}
              disabled={previewLoading || generating || !configId || batchMode}
              className="bg-blue-50 border-blue-200 hover:bg-blue-100 text-blue-700 disabled:bg-gray-50 disabled:text-gray-400"
              title={batchMode ? "批量模式下不支持预览" : "预览生成的代码"}
            >
              {previewLoading ? (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              ) : (
                <FileText className="h-4 w-4 mr-2" />
              )}
              预览代码
            </Button>

            <Button
              onClick={handleGenerate}
              disabled={generating || (!batchMode && !configId) || (batchMode && configIds.length === 0)}
            >
              {generating ? (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              ) : (
                <Play className="h-4 w-4 mr-2" />
              )}
              {generating ? '生成中...' : '开始生成'}
            </Button>
          </div>
        </TabsContent>

        {/* 代码预览 */}
        <TabsContent value="preview" className="space-y-4">
          {batchMode ? (
            <Card>
              <CardContent className="flex items-center justify-center h-64">
                <div className="text-center text-gray-500">
                  <FileText className="h-12 w-12 mx-auto mb-4 opacity-50" />
                  <p className="text-lg font-medium mb-2">批量模式不支持预览</p>
                  <p className="text-sm">批量生成模式下无法预览代码，请切换到单个表模式使用预览功能</p>
                </div>
              </CardContent>
            </Card>
          ) : previewData ? (
            <PreviewContent previewData={previewData} />
          ) : (
            <Card>
              <CardContent className="flex items-center justify-center h-64">
                <div className="text-center text-gray-500">
                  <FileText className="h-12 w-12 mx-auto mb-4 opacity-50" />
                  <p className="text-lg font-medium mb-2">暂无预览数据</p>
                  <p className="text-sm">请先在生成选项中点击"预览代码"按钮</p>
                </div>
              </CardContent>
            </Card>
          )}
        </TabsContent>

        {/* 生成结果 */}
        <TabsContent value="result" className="space-y-4">
          {/* 生成进度 */}
          {progress && (
            <Card>
              <CardHeader>
                <CardTitle className="flex items-center space-x-2">
                  {progress.status === 'generating' && <Loader2 className="h-5 w-5 animate-spin" />}
                  {progress.status === 'completed' && <CheckCircle className="h-5 w-5 text-green-600" />}
                  {progress.status === 'failed' && <XCircle className="h-5 w-5 text-red-600" />}
                  {progress.status === 'preparing' && <Clock className="h-5 w-5 text-blue-600" />}
                  <span>生成进度</span>
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div>
                  <div className="flex justify-between text-sm mb-2">
                    <span>{progress.message}</span>
                    <span>{progress.completedCount}/{progress.totalCount}</span>
                  </div>
                  <Progress value={progress.percentage} className="w-full" />
                </div>
                
                {progress.currentTable && (
                  <div className="text-sm text-gray-600">
                    当前处理: {progress.currentTable}
                  </div>
                )}
              </CardContent>
            </Card>
          )}

          {/* 生成结果 */}
          {result ? (
            <ResultContent result={result} batchMode={batchMode} />
          ) : (
            <Card>
              <CardContent className="flex items-center justify-center h-64">
                <div className="text-center text-gray-500">
                  <CheckCircle className="h-12 w-12 mx-auto mb-4 opacity-50" />
                  <p>暂无生成结果</p>
                  <p className="text-sm">请先在生成选项中点击"开始生成"</p>
                </div>
              </CardContent>
            </Card>
          )}
        </TabsContent>
      </Tabs>
    </div>
  )
}

// 预览内容组件
function PreviewContent({ previewData }: { previewData: Record<string, string> }) {
  const [selectedFile, setSelectedFile] = useState<string>('')
  const fileNames = Object.keys(previewData)

  // 默认选择第一个文件
  if (!selectedFile && fileNames.length > 0) {
    setSelectedFile(fileNames[0])
  }

  // 根据文件扩展名确定语言
  const getLanguage = (fileName: string) => {
    const ext = fileName.split('.').pop()?.toLowerCase()
    switch (ext) {
      case 'java':
        return 'java'
      case 'ts':
      case 'tsx':
        return 'typescript'
      case 'js':
      case 'jsx':
        return 'javascript'
      case 'json':
        return 'json'
      case 'xml':
        return 'xml'
      case 'sql':
        return 'sql'
      case 'yml':
      case 'yaml':
        return 'yaml'
      default:
        return 'text'
    }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-4 gap-4">
      {/* 文件列表 */}
      <Card className="lg:col-span-1">
        <CardHeader>
          <CardTitle className="text-sm">文件列表</CardTitle>
        </CardHeader>
        <CardContent>
          <ScrollArea className="h-96">
            <div className="space-y-1">
              {fileNames.map((fileName) => (
                <Button
                  key={fileName}
                  variant={selectedFile === fileName ? "default" : "ghost"}
                  size="sm"
                  className="w-full justify-start text-left"
                  onClick={() => setSelectedFile(fileName)}
                >
                  <FileText className="h-4 w-4 mr-2 shrink-0" />
                  <span className="truncate">{fileName}</span>
                </Button>
              ))}
            </div>
          </ScrollArea>
        </CardContent>
      </Card>

      {/* 代码内容 */}
      <Card className="lg:col-span-3">
        <CardHeader>
          <CardTitle className="text-sm flex items-center space-x-2">
            <FileText className="h-4 w-4" />
            <span>{selectedFile}</span>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="h-96 border rounded-lg overflow-hidden">
            <MonacoEditor
              height="100%"
              language={getLanguage(selectedFile)}
              value={previewData[selectedFile] || ''}
              options={{
                readOnly: true,
                minimap: { enabled: false },
                scrollBeyondLastLine: false,
                fontSize: 13,
                lineNumbers: 'on',
                wordWrap: 'on',
                automaticLayout: true,
                theme: 'vs',
              }}
            />
          </div>
        </CardContent>
      </Card>
    </div>
  )
}

// 结果内容组件
function ResultContent({ 
  result, 
  batchMode 
}: { 
  result: GenerationResult | BatchGenerationResult
  batchMode: boolean 
}) {
  return (
    <div className="space-y-4">
      {/* 结果概览 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center space-x-2">
            {result.success ? (
              <CheckCircle className="h-5 w-5 text-green-600" />
            ) : (
              <XCircle className="h-5 w-5 text-red-600" />
            )}
            <span>生成结果</span>
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            <div className="text-center">
              <div className="text-2xl font-bold text-blue-600">
                {batchMode ? (result as BatchGenerationResult).successCount : (result.success ? 1 : 0)}
              </div>
              <div className="text-sm text-gray-600">成功</div>
            </div>
            
            {batchMode && (
              <div className="text-center">
                <div className="text-2xl font-bold text-red-600">
                  {(result as BatchGenerationResult).failureCount}
                </div>
                <div className="text-sm text-gray-600">失败</div>
              </div>
            )}
            
            <div className="text-center">
              <div className="text-2xl font-bold text-green-600">
                {batchMode ? (result as BatchGenerationResult).totalFiles : (result as GenerationResult).files?.length || 0}
              </div>
              <div className="text-sm text-gray-600">文件数</div>
            </div>
            
            {(('duration' in result && result.duration) || ('totalDuration' in result && result.totalDuration)) && (
              <div className="text-center">
                <div className="text-2xl font-bold text-purple-600">
                  {Math.round((('duration' in result && result.duration) || ('totalDuration' in result && result.totalDuration) || 0) / 1000)}s
                </div>
                <div className="text-sm text-gray-600">耗时</div>
              </div>
            )}
          </div>

          <Separator />

          <div>
            <p className="text-sm text-gray-600 mb-2">生成消息:</p>
            <p className={`text-sm ${result.success ? 'text-green-600' : 'text-red-600'}`}>
              {result.message}
            </p>
          </div>

          {!result.success && (result as GenerationResult).errorDetail && (
            <Alert>
              <XCircle className="h-4 w-4" />
              <AlertDescription>
                {(result as GenerationResult).errorDetail}
              </AlertDescription>
            </Alert>
          )}
        </CardContent>
      </Card>

      {/* 详细结果 */}
      {batchMode ? (
        <BatchResultDetails result={result as BatchGenerationResult} />
      ) : (
        <SingleResultDetails result={result as GenerationResult} />
      )}
    </div>
  )
}

// 单个结果详情
function SingleResultDetails({ result }: { result: GenerationResult }) {
  if (!result.files || result.files.length === 0) {
    return null
  }

  const filesByType = result.files.reduce((acc, file) => {
    if (!acc[file.fileType]) {
      acc[file.fileType] = []
    }
    acc[file.fileType].push(file)
    return acc
  }, {} as Record<string, GeneratedFile[]>)

  return (
    <Card>
      <CardHeader>
        <CardTitle>生成的文件</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="space-y-4">
          {Object.entries(filesByType).map(([fileType, files]) => (
            <div key={fileType}>
              <h4 className="font-medium mb-2 flex items-center space-x-2">
                <Badge variant="outline">{fileType}</Badge>
                <span className="text-sm text-gray-600">({files.length} 个文件)</span>
              </h4>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
                {files.map((file, index) => (
                  <div key={index} className="flex items-center space-x-2 p-2 bg-gray-50 rounded">
                    <FileText className="h-4 w-4 text-gray-500" />
                    <span className="text-sm truncate">{file.fileName}</span>
                    {file.fileSize && (
                      <Badge variant="secondary" className="text-xs">
                        {Math.round(file.fileSize / 1024)}KB
                      </Badge>
                    )}
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      </CardContent>
    </Card>
  )
}

// 批量结果详情
function BatchResultDetails({ result }: { result: BatchGenerationResult }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>批量生成详情</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="space-y-4">
          {result.results.map((singleResult, index) => (
            <div key={index} className="border rounded-lg p-4">
              <div className="flex items-center justify-between mb-2">
                <h4 className="font-medium flex items-center space-x-2">
                  {singleResult.success ? (
                    <CheckCircle className="h-4 w-4 text-green-600" />
                  ) : (
                    <XCircle className="h-4 w-4 text-red-600" />
                  )}
                  <span>{singleResult.tableName}</span>
                </h4>
                <Badge variant={singleResult.success ? "default" : "destructive"}>
                  {singleResult.success ? '成功' : '失败'}
                </Badge>
              </div>
              
              <p className="text-sm text-gray-600 mb-2">{singleResult.message}</p>
              
              {singleResult.success && singleResult.files && (
                <div className="text-sm text-gray-500">
                  生成了 {singleResult.files.length} 个文件
                </div>
              )}
              
              {!singleResult.success && singleResult.errorDetail && (
                <p className="text-sm text-red-600">{singleResult.errorDetail}</p>
              )}
            </div>
          ))}
        </div>
      </CardContent>
    </Card>
  )
}