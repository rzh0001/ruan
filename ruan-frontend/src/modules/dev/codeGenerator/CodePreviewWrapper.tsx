'use client'

import { useState, useEffect, useCallback } from 'react'
import { Button } from '@/components/ui/button'
import { ScrollArea } from '@/components/ui/scroll-area'
import { Badge } from '@/components/ui/badge'
import { 
  FileText, 
  Code, 
  Database, 
  Globe, 
  Loader2,
  AlertCircle,
  RefreshCw,
  Play
} from 'lucide-react'
import { toast } from 'sonner'
import dynamic from 'next/dynamic'

import { generationApi } from './generation.api'
import { CodeGeneratorConfigDialog } from './CodeGeneratorConfigDialog'
import type { CodeGenerationConfig } from './CodeGeneratorConfigDialog'
import type { GenerationOptions } from './types'

// 动态导入Monaco Editor以避免SSR问题
const MonacoEditor = dynamic(() => import('@monaco-editor/react'), {
  ssr: false,
  loading: () => <div className="h-full flex items-center justify-center">加载编辑器中...</div>
})

interface CodePreviewWrapperProps {
  configId: number
  tableName?: string
}

export function CodePreviewWrapper({ configId, tableName }: CodePreviewWrapperProps) {
  const [previewData, setPreviewData] = useState<Record<string, string> | null>(null)
  const [loading, setLoading] = useState(false)
  const [selectedFile, setSelectedFile] = useState<string>('')
  const [error, setError] = useState<string | null>(null)
  
  // 代码生成对话框状态
  const [isGeneratorOpen, setIsGeneratorOpen] = useState(false)

  // 加载预览数据
  const loadPreview = useCallback(async () => {
    if (!configId) {
      setError('缺少配置ID参数')
      return
    }

    try {
      setLoading(true)
      setError(null)
      
      const response = await generationApi.previewCode(configId, {
        genEntity: true,
        genController: true,
        genService: true,
        genMapper: true,
        genDto: true,
        genFrontend: true,
        overwrite: false,
      })
      
      setPreviewData(response.data)
      
      // 默认选择第一个文件（只在没有选中文件时）
      if (Object.keys(response.data).length > 0) {
        // 临时创建排序逻辑来选择第一个文件
        const filesWithInfo = Object.keys(response.data).map(fileName => ({
          fileName,
          ...getFileTypeInfo(fileName)
        }))
        const sortedFiles = filesWithInfo.sort((a, b) => a.order - b.order)
        setSelectedFile(sortedFiles[0].fileName)
      }
      
      toast.success('代码预览加载成功')
    } catch (error) {
      console.error('加载预览失败:', error)
      setError('加载预览失败')
      toast.error('加载预览失败')
    } finally {
      setLoading(false)
    }
  }, [configId]) // 移除 selectedFile 依赖

  // 自动加载预览数据
  useEffect(() => {
    if (configId) {
      loadPreview()
    }
  }, [configId, loadPreview])

  // 获取文件类型信息
  const getFileTypeInfo = (fileName: string) => {
    // 后端文件 - 按重要性排序，实体类最前
    if (fileName.includes('Entity.java') || fileName.endsWith('.java') && !fileName.includes('Controller') && !fileName.includes('Service') && !fileName.includes('Mapper') && !fileName.includes('Dto')) {
      return { type: 'backend', category: 'Entity', order: 1 }
    }
    if (fileName.includes('Controller.java')) return { type: 'backend', category: 'Controller', order: 2 }
    if (fileName.includes('ServiceImpl.java')) return { type: 'backend', category: 'ServiceImpl', order: 4 }
    if (fileName.includes('Service.java') && !fileName.includes('ServiceImpl')) return { type: 'backend', category: 'Service', order: 3 }
    if (fileName.includes('Mapper.java')) return { type: 'backend', category: 'Mapper', order: 5 }
    if (fileName.includes('CreateDto.java')) return { type: 'backend', category: 'CreateDto', order: 6 }
    if (fileName.includes('UpdateDto.java')) return { type: 'backend', category: 'UpdateDto', order: 7 }
    if (fileName.includes('QueryDto.java')) return { type: 'backend', category: 'QueryDto', order: 8 }
    if (fileName.includes('Dto.java')) return { type: 'backend', category: 'DTO', order: 9 }
    
    // 前端文件 - 从order 20开始
    if (fileName.includes('.types.ts')) return { type: 'frontend', category: 'Types', order: 20 }
    if (fileName.includes('.api.ts')) return { type: 'frontend', category: 'API', order: 21 }
    if (fileName.includes('.hooks.ts')) return { type: 'frontend', category: 'Hooks', order: 22 }
    if (fileName.includes('Form.tsx')) return { type: 'frontend', category: 'Form', order: 23 }
    if (fileName.includes('ListPanel.tsx') || fileName.includes('List.tsx')) return { type: 'frontend', category: 'List', order: 24 }
    if (fileName.includes('Page.tsx')) return { type: 'frontend', category: 'Page', order: 25 }
    
    // 其他TypeScript/React文件归类为前端
    if (fileName.endsWith('.ts') || fileName.endsWith('.tsx')) {
      return { type: 'frontend', category: 'Component', order: 26 }
    }
    
    // 其他Java文件归类为后端
    if (fileName.endsWith('.java')) {
      return { type: 'backend', category: 'Java', order: 10 }
    }
    
    // 配置文件等其他文件
    if (fileName.endsWith('.xml') || fileName.endsWith('.yml') || fileName.endsWith('.yaml') || fileName.endsWith('.properties')) {
      return { type: 'backend', category: 'Config', order: 11 }
    }
    
    return { type: 'other', category: 'Other', order: 99 }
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

  // 处理代码生成
  const handleGenerate = async (config: CodeGenerationConfig) => {
    if (!configId) {
      toast.error('缺少配置ID参数')
      return
    }

    try {
      // 转换为GenerationOptions格式
      const options: GenerationOptions = {
        ...config,
        overwrite: false, // 默认不覆盖
      }
      
      const response = await generationApi.generateCode(configId, options)
      
      if (response.data.success) {
        toast.success('代码生成成功！')
        // 重新加载预览
        loadPreview()
      } else {
        toast.error('代码生成失败：' + response.data.message)
      }
    } catch (error) {
      console.error('代码生成失败:', error)
      toast.error('代码生成失败')
    }
  }

  if (error) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <AlertCircle className="h-12 w-12 mx-auto mb-4 text-red-500" />
          <h3 className="text-lg font-medium text-gray-900 mb-2">加载失败</h3>
          <p className="text-gray-600 mb-4">{error}</p>
          <Button onClick={loadPreview}>
            <RefreshCw className="h-4 w-4 mr-2" />
            重试
          </Button>
        </div>
      </div>
    )
  }

  if (loading) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <Loader2 className="h-8 w-8 animate-spin mx-auto mb-4 text-blue-600" />
          <p className="text-gray-600">加载代码预览中...</p>
        </div>
      </div>
    )
  }

  if (!previewData || Object.keys(previewData).length === 0) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <Code className="h-12 w-12 mx-auto mb-4 text-gray-400" />
          <h3 className="text-lg font-medium text-gray-900 mb-2">暂无预览数据</h3>
          <p className="text-gray-600 mb-4">点击下方按钮生成代码预览</p>
          <Button onClick={loadPreview}>
            <Play className="h-4 w-4 mr-2" />
            生成预览
          </Button>
        </div>
      </div>
    )
  }

  // 按类型分组文件
  const filesByType = Object.keys(previewData).reduce((acc, fileName) => {
    const fileInfo = getFileTypeInfo(fileName)
    if (!acc[fileInfo.type]) {
      acc[fileInfo.type] = []
    }
    acc[fileInfo.type].push({
      fileName,
      ...fileInfo
    })
    return acc
  }, {} as Record<string, Array<{ fileName: string; type: string; category: string; order: number }>>)

  // 排序文件
  Object.keys(filesByType).forEach(type => {
    filesByType[type].sort((a, b) => a.order - b.order)
  })

  return (
    <div className="h-full flex flex-col">
      {/* 工具栏 */}
      <div className="shrink-0 border-b bg-white p-3">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-gray-900">代码预览</h2>
            <p className="text-sm text-gray-600">
              {tableName && `表: ${tableName} | `}
              共 {Object.keys(previewData).length} 个文件
            </p>
          </div>
          
          <div className="flex items-center space-x-2">
            <Button variant="outline" onClick={loadPreview} disabled={loading}>
              <RefreshCw className="h-4 w-4 mr-2" />
              刷新预览
            </Button>
            <Button onClick={() => setIsGeneratorOpen(true)}>
              <Play className="h-4 w-4 mr-2" />
              生成代码
            </Button>
          </div>
        </div>
      </div>

      {/* 主要内容 */}
      <div className="flex-1 flex overflow-hidden">
        {/* 文件列表 */}
        <div className="w-80 border-r bg-gray-50 flex flex-col">
          <div className="p-3 border-b bg-white">
            <h3 className="font-medium text-gray-900">文件列表</h3>
          </div>
          
          <ScrollArea className="flex-1">
            <div className="p-2 space-y-4">
              {/* 按类型顺序显示：后端 -> 前端 -> 其他 */}
              {['backend', 'frontend', 'other'].map(type => {
                const files = filesByType[type]
                if (!files || files.length === 0) return null
                
                return (
                  <div key={type}>
                    <div className="flex items-center space-x-2 mb-2">
                      {type === 'backend' && <Database className="h-4 w-4 text-blue-600" />}
                      {type === 'frontend' && <Globe className="h-4 w-4 text-green-600" />}
                      {type === 'other' && <FileText className="h-4 w-4 text-gray-600" />}
                      <span className="text-sm font-medium text-gray-700">
                        {type === 'backend' ? '后端代码' : type === 'frontend' ? '前端代码' : '其他文件'}
                      </span>
                      <Badge variant="secondary" className="text-xs">
                        {files.length}
                      </Badge>
                    </div>
                    
                    <div className="space-y-1 ml-6">
                      {files.map(({ fileName, category }) => (
                        <button
                          key={fileName}
                          onClick={() => setSelectedFile(fileName)}
                          className={`w-full text-left px-2 py-1 rounded text-sm transition-colors ${
                            selectedFile === fileName
                              ? 'bg-blue-100 text-blue-900 border border-blue-200'
                              : 'hover:bg-gray-100 text-gray-700'
                          }`}
                        >
                          <div className="flex items-center space-x-2">
                            <FileText className="h-3 w-3 shrink-0" />
                            <div className="min-w-0 flex-1">
                              <div className="text-sm font-medium">{category}</div>
                            </div>
                          </div>
                        </button>
                      ))}
                    </div>
                  </div>
                )
              })}
            </div>
          </ScrollArea>
        </div>

        {/* 代码内容 */}
        <div className="flex-1 flex flex-col">
          {selectedFile ? (
            <>
              <div className="shrink-0 border-b bg-white p-3">
                <div className="flex items-center space-x-2">
                  <FileText className="h-4 w-4 text-gray-500" />
                  <span className="font-mono text-sm text-gray-900">{selectedFile}</span>
                  <Badge variant="outline" className="text-xs">
                    {getLanguage(selectedFile)}
                  </Badge>
                </div>
              </div>
              
              <div className="flex-1">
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
            </>
          ) : (
            <div className="flex-1 flex items-center justify-center">
              <div className="text-center text-gray-500">
                <FileText className="h-12 w-12 mx-auto mb-4 opacity-50" />
                <p className="text-lg font-medium mb-2">选择文件查看代码</p>
                <p className="text-sm">从左侧文件列表中选择要查看的文件</p>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* 代码生成配置对话框 */}
      <CodeGeneratorConfigDialog
        open={isGeneratorOpen}
        onOpenChange={setIsGeneratorOpen}
        tableConfigId={configId}
        onGenerate={handleGenerate}
      />
    </div>
  )
}