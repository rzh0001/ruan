'use client'

import React, { useState, useEffect, useMemo } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Separator } from '@/components/ui/separator'
import { 
  Code, 
  Download, 
  Copy, 
  RefreshCw, 
  FileText, 
  Settings,
  Eye,
  AlertCircle,
  CheckCircle
} from 'lucide-react'
import { toast } from 'sonner'
import { Loading } from '@/modules/commons/components/Loading'
import { usePreviewCode, useDownloadCode } from '../hooks/useGenerator'

import type { 
  CodeGenConfig, 
  CodeGenFieldConfig, 
  GenerationOptions,
  GeneratedFile
} from '../types'

// Monaco Editor 动态导入
const MonacoEditor = React.lazy(() => 
  import('@monaco-editor/react').then(module => ({ default: module.default }))
)

interface CodePreviewProps {
  /** 表配置 */
  config: CodeGenConfig
  /** 字段配置列表 */
  fieldConfigs: CodeGenFieldConfig[]
}

/**
 * 代码预览组件
 * 提供实时代码预览功能，支持多文件切换和Monaco Editor
 */
export function CodePreview({ config, fieldConfigs }: CodePreviewProps) {
  // 状态管理
  const [generationOptions, setGenerationOptions] = useState<GenerationOptions>({
    genEntity: true,
    genController: true,
    genService: true,
    genMapper: true,
    genDto: true,
    genVo: true,
    genFrontend: true,
  })
  const [selectedFile, setSelectedFile] = useState<string>('')
  const [previewFiles, setPreviewFiles] = useState<GeneratedFile[]>([])
  const [autoRefresh, setAutoRefresh] = useState(true)

  // API Hooks
  const previewCodeMutation = usePreviewCode()
  const downloadCodeMutation = useDownloadCode()

  // 根据配置初始化生成选项
  useEffect(() => {
    if (config) {
      setGenerationOptions({
        genEntity: (config.genEntity || 0) === 1,
        genController: (config.genController || 0) === 1,
        genService: (config.genService || 0) === 1,
        genMapper: (config.genMapper || 0) === 1,
        genDto: (config.genDto || 0) === 1,
        genVo: (config.genVo || 0) === 1,
        genFrontend: (config.genFrontend || 0) === 1,
      })
    }
  }, [config])

  // 自动刷新预览
  useEffect(() => {
    if (autoRefresh && config && fieldConfigs.length > 0) {
      handlePreview()
    }
  }, [config, fieldConfigs, generationOptions, autoRefresh])

  // 处理预览
  const handlePreview = async () => {
    if (!config) {
      toast.error('请先选择表并完成基础配置')
      return
    }

    try {
      const response = await previewCodeMutation.mutateAsync({
        configId: config.id,
        options: generationOptions,
      })

      // 从响应中提取数据
      const result = response.data || response
      
      if (result && result.success && result.files) {
        setPreviewFiles(result.files)
        // 如果没有选中文件或选中的文件不存在，选择第一个文件
        if (!selectedFile || !result.files.find(f => f.fileName === selectedFile)) {
          setSelectedFile(result.files[0]?.fileName || '')
        }
      } else {
        toast.error(result?.message || '预览失败')
        setPreviewFiles([])
      }
    } catch (error) {
      console.error('预览代码失败:', error)
      setPreviewFiles([])
    }
  }

  // 处理下载
  const handleDownload = async () => {
    if (!config) {
      toast.error('请先选择表并完成基础配置')
      return
    }

    try {
      await downloadCodeMutation.mutateAsync({
        configId: config.id,
        options: generationOptions,
      })
    } catch (error) {
      console.error('下载代码失败:', error)
    }
  }

  // 复制代码到剪贴板
  const handleCopyCode = async () => {
    const currentFile = previewFiles.find(f => f.fileName === selectedFile)
    if (!currentFile) {
      toast.error('没有可复制的代码')
      return
    }

    try {
      await navigator.clipboard.writeText(currentFile.content)
      toast.success('代码已复制到剪贴板')
    } catch (error) {
      toast.error('复制失败')
    }
  }

  // 处理生成选项变更
  const handleOptionChange = (option: keyof GenerationOptions, value: boolean) => {
    setGenerationOptions(prev => ({
      ...prev,
      [option]: value,
    }))
  }

  // 获取文件语言类型
  const getFileLanguage = (fileName: string): string => {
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
      case 'xml':
        return 'xml'
      case 'json':
        return 'json'
      case 'sql':
        return 'sql'
      default:
        return 'text'
    }
  }

  // 获取文件类型图标
  const getFileTypeIcon = (fileName: string) => {
    const ext = fileName.split('.').pop()?.toLowerCase()
    switch (ext) {
      case 'java':
        return '☕'
      case 'ts':
      case 'tsx':
        return '🔷'
      case 'js':
      case 'jsx':
        return '🟨'
      case 'xml':
        return '📄'
      case 'json':
        return '📋'
      case 'sql':
        return '🗃️'
      default:
        return '📄'
    }
  }

  // 按文件类型分组
  const groupedFiles = useMemo(() => {
    const groups: Record<string, GeneratedFile[]> = {
      backend: [],
      frontend: [],
      other: [],
    }

    previewFiles.forEach(file => {
      const ext = file.fileName.split('.').pop()?.toLowerCase()
      if (ext === 'java' || ext === 'xml') {
        groups.backend.push(file)
      } else if (ext === 'ts' || ext === 'tsx' || ext === 'js' || ext === 'jsx') {
        groups.frontend.push(file)
      } else {
        groups.other.push(file)
      }
    })

    return groups
  }, [previewFiles])

  const currentFile = previewFiles.find(f => f.fileName === selectedFile)

  return (
    <div className="space-y-6">
      {/* 生成选项配置 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <div className="flex items-center">
              <Settings className="mr-2 h-5 w-5" />
              生成选项
            </div>
            <div className="flex items-center space-x-2">
              <Button
                variant="outline"
                size="sm"
                onClick={() => setAutoRefresh(!autoRefresh)}
              >
                <Eye className="h-4 w-4 mr-2" />
                {autoRefresh ? '自动预览' : '手动预览'}
              </Button>
              <Button
                onClick={handlePreview}
                disabled={previewCodeMutation.isPending}
                size="sm"
              >
                <RefreshCw className="h-4 w-4 mr-2" />
                {previewCodeMutation.isPending ? '预览中...' : '刷新预览'}
              </Button>
            </div>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-4">
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">实体类</label>
              <input
                type="checkbox"
                checked={generationOptions.genEntity}
                onChange={(e) => handleOptionChange('genEntity', e.target.checked)}
                className="rounded"
              />
            </div>
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">控制器</label>
              <input
                type="checkbox"
                checked={generationOptions.genController}
                onChange={(e) => handleOptionChange('genController', e.target.checked)}
                className="rounded"
              />
            </div>
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">服务层</label>
              <input
                type="checkbox"
                checked={generationOptions.genService}
                onChange={(e) => handleOptionChange('genService', e.target.checked)}
                className="rounded"
              />
            </div>
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">Mapper</label>
              <input
                type="checkbox"
                checked={generationOptions.genMapper}
                onChange={(e) => handleOptionChange('genMapper', e.target.checked)}
                className="rounded"
              />
            </div>
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">DTO</label>
              <input
                type="checkbox"
                checked={generationOptions.genDto}
                onChange={(e) => handleOptionChange('genDto', e.target.checked)}
                className="rounded"
              />
            </div>
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">VO</label>
              <input
                type="checkbox"
                checked={generationOptions.genVo}
                onChange={(e) => handleOptionChange('genVo', e.target.checked)}
                className="rounded"
              />
            </div>
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium">前端代码</label>
              <input
                type="checkbox"
                checked={generationOptions.genFrontend}
                onChange={(e) => handleOptionChange('genFrontend', e.target.checked)}
                className="rounded"
              />
            </div>
          </div>
        </CardContent>
      </Card>

      {/* 代码预览区域 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <div className="flex items-center">
              <Code className="mr-2 h-5 w-5" />
              代码预览
              {previewFiles.length > 0 && (
                <Badge variant="secondary" className="ml-2">
                  {previewFiles.length} 个文件
                </Badge>
              )}
            </div>
            <div className="flex items-center space-x-2">
              {currentFile && (
                <Button
                  variant="outline"
                  size="sm"
                  onClick={handleCopyCode}
                >
                  <Copy className="h-4 w-4 mr-2" />
                  复制代码
                </Button>
              )}
              <Button
                onClick={handleDownload}
                disabled={downloadCodeMutation.isPending || previewFiles.length === 0}
                size="sm"
              >
                <Download className="h-4 w-4 mr-2" />
                {downloadCodeMutation.isPending ? '下载中...' : '下载代码'}
              </Button>
            </div>
          </CardTitle>
        </CardHeader>
        <CardContent>
          {previewCodeMutation.isPending ? (
            <div className="flex flex-col items-center justify-center py-12">
              <Loading />
              <p className="text-gray-500 mt-4">正在生成代码预览...</p>
            </div>
          ) : previewFiles.length === 0 ? (
            <div className="text-center py-12 text-gray-500">
              <Code className="mx-auto h-12 w-12 mb-4 opacity-50" />
              <h3 className="text-lg font-medium text-gray-900 mb-2">暂无预览内容</h3>
              <p className="mb-4">请点击"刷新预览"按钮生成代码预览</p>
              <Button onClick={handlePreview} disabled={previewCodeMutation.isPending}>
                <RefreshCw className="h-4 w-4 mr-2" />
                生成预览
              </Button>
            </div>
          ) : (
            <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
              {/* 文件列表 */}
              <div className="lg:col-span-1">
                <div className="space-y-4">
                  <h4 className="font-medium text-sm text-gray-700">文件列表</h4>
                  
                  <Tabs defaultValue="backend" className="w-full">
                    <TabsList className="grid w-full grid-cols-2">
                      <TabsTrigger value="backend">后端</TabsTrigger>
                      <TabsTrigger value="frontend">前端</TabsTrigger>
                    </TabsList>
                    
                    <TabsContent value="backend" className="space-y-2 mt-4">
                      {groupedFiles.backend.length === 0 ? (
                        <p className="text-sm text-gray-500">无后端文件</p>
                      ) : (
                        groupedFiles.backend.map((file) => (
                          <div
                            key={file.fileName}
                            className={`
                              p-2 rounded cursor-pointer text-sm transition-colors
                              ${selectedFile === file.fileName
                                ? 'bg-blue-100 text-blue-900 border border-blue-200'
                                : 'hover:bg-gray-100'
                              }
                            `}
                            onClick={() => setSelectedFile(file.fileName)}
                          >
                            <div className="flex items-center">
                              <span className="mr-2">{getFileTypeIcon(file.fileName)}</span>
                              <span className="truncate">{file.fileName}</span>
                            </div>
                            <div className="text-xs text-gray-500 mt-1">
                              {file.fileType}
                            </div>
                          </div>
                        ))
                      )}
                    </TabsContent>
                    
                    <TabsContent value="frontend" className="space-y-2 mt-4">
                      {groupedFiles.frontend.length === 0 ? (
                        <p className="text-sm text-gray-500">无前端文件</p>
                      ) : (
                        groupedFiles.frontend.map((file) => (
                          <div
                            key={file.fileName}
                            className={`
                              p-2 rounded cursor-pointer text-sm transition-colors
                              ${selectedFile === file.fileName
                                ? 'bg-blue-100 text-blue-900 border border-blue-200'
                                : 'hover:bg-gray-100'
                              }
                            `}
                            onClick={() => setSelectedFile(file.fileName)}
                          >
                            <div className="flex items-center">
                              <span className="mr-2">{getFileTypeIcon(file.fileName)}</span>
                              <span className="truncate">{file.fileName}</span>
                            </div>
                            <div className="text-xs text-gray-500 mt-1">
                              {file.fileType}
                            </div>
                          </div>
                        ))
                      )}
                    </TabsContent>
                  </Tabs>
                </div>
              </div>

              {/* 代码编辑器 */}
              <div className="lg:col-span-3">
                {currentFile ? (
                  <div className="space-y-4">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center space-x-2">
                        <span className="text-lg">{getFileTypeIcon(currentFile.fileName)}</span>
                        <h4 className="font-medium">{currentFile.fileName}</h4>
                        <Badge variant="outline">{currentFile.fileType}</Badge>
                      </div>
                      <div className="text-sm text-gray-500">
                        {currentFile.filePath}
                      </div>
                    </div>
                    
                    <div className="border rounded-lg overflow-hidden">
                      <React.Suspense fallback={
                        <div className="h-96 flex items-center justify-center">
                          <Loading />
                        </div>
                      }>
                        <MonacoEditor
                          height="500px"
                          language={getFileLanguage(currentFile.fileName)}
                          value={currentFile.content}
                          options={{
                            readOnly: true,
                            minimap: { enabled: false },
                            scrollBeyondLastLine: false,
                            fontSize: 14,
                            lineNumbers: 'on',
                            wordWrap: 'on',
                            theme: 'vs-light',
                          }}
                        />
                      </React.Suspense>
                    </div>
                  </div>
                ) : (
                  <div className="text-center py-12 text-gray-500">
                    <FileText className="mx-auto h-12 w-12 mb-4 opacity-50" />
                    <p>请从左侧选择一个文件查看代码</p>
                  </div>
                )}
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}