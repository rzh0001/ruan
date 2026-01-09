'use client'

import { useState, useEffect } from 'react'
import { useSearchParams } from 'next/navigation'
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

// 动态导入Monaco Editor以避免SSR问题
const MonacoEditor = dynamic(() => import('@monaco-editor/react'), {
  ssr: false,
  loading: () => <div className="h-full flex items-center justify-center">加载编辑器中...</div>
})

export function CodePreviewPage() {
  const searchParams = useSearchParams()
  const configId = searchParams.get('configId')
  const tableName = searchParams.get('tableName')
  
  const [previewData, setPreviewData] = useState<Record<string, string> | null>(null)
  const [loading, setLoading] = useState(false)
  const [selectedFile, setSelectedFile] = useState<string>('')
  const [error, setError] = useState<string | null>(null)
  
  // 代码生成对话框状态
  const [isGeneratorOpen, setIsGeneratorOpen] = useState(false)

  // 加载预览数据
  const loadPreview = async () => {
    if (!configId) {
      setError('缺少配置ID参数')
      return
    }

    try {
      setLoading(true)
      setError(null)
      
      const response = await generationApi.previewCode(parseInt(configId), {
        genEntity: true,
        genController: true,
        genService: true,
        genMapper: true,
        genDto: true,
        genFrontend: true,
        overwrite: false,
      })
      
      setPreviewData(response.data)
      
      // 默认选择第一个文件
      if (Object.keys(response.data).length > 0 && !selectedFile) {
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
      setError('加载预览失败，请重试')
      toast.error('加载预览失败')
    } finally {
      setLoading(false)
    }
  }

  // 页面加载时自动加载预览
  useEffect(() => {
    loadPreview()
  }, [configId]) // eslint-disable-line react-hooks/exhaustive-deps

  // 打开代码生成对话框
  const openGeneratorDialog = () => {
    setIsGeneratorOpen(true)
  }

  // 处理代码生成
  const handleGenerate = async (config: CodeGenerationConfig) => {
    if (!configId) {
      toast.error('缺少配置ID参数')
      return
    }

    try {
      const response = await generationApi.generateCode(parseInt(configId), {
        genEntity: config.genEntity,
        genController: config.genController,
        genService: config.genService,
        genMapper: config.genMapper,
        genDto: config.genDto,
        genFrontend: config.genFrontend,
        overwrite: true, // 预览页面生成时默认覆盖
      })
      
      if (response.data.success) {
        toast.success(`代码生成成功：${response.data.tableName || tableName}`)
        // 生成成功后刷新预览
        loadPreview()
      } else {
        toast.error(`代码生成失败：${response.data.message}`)
      }
    } catch (error) {
      console.error('代码生成失败:', error)
      toast.error('代码生成失败')
    }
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

  // 获取文件类型信息
  const getFileTypeInfo = (fileName: string) => {
    // 后端文件类型 - 更精确的匹配逻辑
    if ((fileName.includes('Entity') || fileName.match(/^[A-Z][a-zA-Z]*\.java$/)) && fileName.endsWith('.java') && !fileName.includes('Controller') && !fileName.includes('Service') && !fileName.includes('Mapper') && !fileName.includes('Dto')) {
      return { label: '实体类', category: 'backend', order: 1, icon: <Code className="h-4 w-4 text-orange-600" /> }
    }
    if (fileName.includes('Controller') && fileName.endsWith('.java')) {
      return { label: '控制器', category: 'backend', order: 2, icon: <Code className="h-4 w-4 text-blue-600" /> }
    }
    if (fileName.includes('Service') && fileName.endsWith('.java') && !fileName.includes('ServiceImpl')) {
      return { label: '服务接口', category: 'backend', order: 3, icon: <Code className="h-4 w-4 text-green-600" /> }
    }
    if (fileName.includes('ServiceImpl') && fileName.endsWith('.java')) {
      return { label: '服务实现', category: 'backend', order: 4, icon: <Code className="h-4 w-4 text-green-700" /> }
    }
    if (fileName.includes('Mapper') && fileName.endsWith('.java')) {
      return { label: '数据访问层', category: 'backend', order: 5, icon: <Database className="h-4 w-4 text-purple-600" /> }
    }
    if (fileName.includes('CreateDto') && fileName.endsWith('.java')) {
      return { label: '创建DTO', category: 'backend', order: 6, icon: <FileText className="h-4 w-4 text-cyan-600" /> }
    }
    if (fileName.includes('UpdateDto') && fileName.endsWith('.java')) {
      return { label: '更新DTO', category: 'backend', order: 7, icon: <FileText className="h-4 w-4 text-cyan-700" /> }
    }
    if (fileName.includes('QueryDto') && fileName.endsWith('.java')) {
      return { label: '查询DTO', category: 'backend', order: 8, icon: <FileText className="h-4 w-4 text-cyan-800" /> }
    }
    if (fileName.includes('VO') && fileName.endsWith('.java')) {
      return { label: '视图对象', category: 'backend', order: 9, icon: <FileText className="h-4 w-4 text-indigo-600" /> }
    }
    
    // 前端文件类型
    if (fileName.includes('.types.ts')) {
      return { label: '类型定义', category: 'frontend', order: 101, icon: <Code className="h-4 w-4 text-blue-500" /> }
    }
    if (fileName.includes('.api.ts')) {
      return { label: 'API服务', category: 'frontend', order: 102, icon: <Globe className="h-4 w-4 text-green-500" /> }
    }
    if (fileName.includes('.hooks.ts')) {
      return { label: '自定义Hooks', category: 'frontend', order: 103, icon: <Code className="h-4 w-4 text-purple-500" /> }
    }
    if (fileName.includes('Form.tsx')) {
      return { label: '表单组件', category: 'frontend', order: 104, icon: <Code className="h-4 w-4 text-pink-500" /> }
    }
    if (fileName.includes('ListPanel.tsx')) {
      return { label: '列表面板', category: 'frontend', order: 105, icon: <Code className="h-4 w-4 text-indigo-500" /> }
    }
    if (fileName.includes('TreePanel.tsx')) {
      return { label: '树形面板', category: 'frontend', order: 106, icon: <Code className="h-4 w-4 text-emerald-500" /> }
    }
    if (fileName.includes('Page.tsx')) {
      return { label: '页面组件', category: 'frontend', order: 107, icon: <Code className="h-4 w-4 text-orange-500" /> }
    }
    if (fileName.endsWith('.tsx') || fileName.endsWith('.jsx')) {
      return { label: '前端组件', category: 'frontend', order: 108, icon: <Code className="h-4 w-4 text-blue-400" /> }
    }
    if (fileName.endsWith('.ts') || fileName.endsWith('.js')) {
      return { label: '前端脚本', category: 'frontend', order: 109, icon: <Code className="h-4 w-4 text-yellow-500" /> }
    }
    
    // 其他文件类型
    if (fileName.endsWith('.sql')) {
      return { label: 'SQL脚本', category: 'other', order: 201, icon: <Database className="h-4 w-4 text-blue-800" /> }
    }
    if (fileName.endsWith('.xml')) {
      return { label: 'XML配置', category: 'other', order: 202, icon: <FileText className="h-4 w-4 text-purple-600" /> }
    }
    if (fileName.endsWith('.json')) {
      return { label: 'JSON配置', category: 'other', order: 203, icon: <FileText className="h-4 w-4 text-green-600" /> }
    }
    
    return { label: '其他文件', category: 'other', order: 999, icon: <FileText className="h-4 w-4 text-gray-600" /> }
  }

  // 对文件进行分组和排序
  const getGroupedAndSortedFiles = () => {
    if (!previewData) return []
    
    const filesWithInfo = Object.keys(previewData).map(fileName => ({
      fileName,
      ...getFileTypeInfo(fileName)
    }))
    
    // 按order排序
    return filesWithInfo.sort((a, b) => a.order - b.order)
  }

  const groupedFiles = getGroupedAndSortedFiles()

  if (!configId) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <AlertCircle className="h-12 w-12 mx-auto mb-4 text-red-500" />
          <h2 className="text-xl font-semibold text-gray-900 mb-2">参数错误</h2>
          <p className="text-gray-600">缺少配置ID参数</p>
        </div>
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面头部 */}
      <div className="shrink-0 bg-white p-2">
        <div className="flex items-center justify-between">
          <div>
            <div className="flex items-center space-x-2 mt-2">
              {tableName && <h2 className="text-xl font-semibold">{tableName}</h2>}
              <Badge variant="secondary">配置ID: {configId}</Badge>
              {groupedFiles.length > 0 && (
                <Badge variant="default">{groupedFiles.length} 个文件</Badge>
              )}
            </div>
          </div>
          
          <div className="flex items-center space-x-2">
            <Button 
              variant="outline" 
              onClick={loadPreview}
              disabled={loading}
            >
              {loading ? (
                <Loader2 className="h-4 w-4 mr-2 animate-spin" />
              ) : (
                <RefreshCw className="h-4 w-4 mr-2" />
              )}
              刷新预览
            </Button>
            
            <Button 
              onClick={openGeneratorDialog}
              disabled={loading}
              className="bg-green-600 hover:bg-green-700 text-white"
            >
              <Play className="h-4 w-4 mr-2" />
              生成代码
            </Button>
          </div>
        </div>
      </div>

      {/* 主要内容 */}
      <div className="flex-1 flex overflow-hidden">
        {loading ? (
          <div className="flex-1 flex items-center justify-center">
            <div className="text-center">
              <Loader2 className="h-8 w-8 mx-auto mb-4 animate-spin text-blue-600" />
              <p className="text-gray-600">正在生成代码预览...</p>
            </div>
          </div>
        ) : error ? (
          <div className="flex-1 flex items-center justify-center">
            <div className="text-center">
              <AlertCircle className="h-12 w-12 mx-auto mb-4 text-red-500" />
              <h2 className="text-xl font-semibold text-gray-900 mb-2">预览失败</h2>
              <p className="text-gray-600 mb-4">{error}</p>
              <Button onClick={loadPreview}>
                <RefreshCw className="h-4 w-4 mr-2" />
                重试
              </Button>
            </div>
          </div>
        ) : previewData && groupedFiles.length > 0 ? (
          <>
            {/* 左侧文件列表 */}
            <div className="w-80 border-r border-gray-200 bg-gray-50/50 flex flex-col">
              <div className="p-4 border-b border-gray-200 bg-white">
                <h2 className="text-sm font-semibold text-gray-900 flex items-center">
                  <FileText className="h-4 w-4 mr-2" />
                  文件列表
                </h2>
              </div>
              
              <ScrollArea className="flex-1">
                <div className="p-4 space-y-6">
                  {/* 后端文件分组 */}
                  {groupedFiles.filter(file => file.category === 'backend').length > 0 && (
                    <div>
                      <div className="flex items-center mb-3">
                        <div className="h-px bg-linear-to-r from-blue-500 to-transparent flex-1"></div>
                        <span className="text-xs font-bold text-blue-600 uppercase tracking-wider px-3">
                          后端代码
                        </span>
                        <div className="h-px bg-linear-to-l from-blue-500 to-transparent flex-1"></div>
                      </div>
                      <div className="space-y-1">
                        {groupedFiles
                          .filter(file => file.category === 'backend')
                          .map((file) => (
                            <button
                              key={file.fileName}
                              className={`w-full text-left p-3 rounded-lg transition-all duration-200 group ${
                                selectedFile === file.fileName
                                  ? 'bg-blue-500 text-white shadow-lg shadow-blue-500/25'
                                  : 'bg-white hover:bg-blue-50 hover:shadow-md border border-gray-100'
                              }`}
                              onClick={() => setSelectedFile(file.fileName)}
                            >
                              <div className="flex items-center space-x-3">
                                <div className={`p-1.5 rounded-md ${
                                  selectedFile === file.fileName 
                                    ? 'bg-white/20' 
                                    : 'bg-gray-100 group-hover:bg-blue-100'
                                }`}>
                                  {file.icon}
                                </div>
                                <span className="text-sm font-medium">{file.label}</span>
                              </div>
                            </button>
                          ))}
                      </div>
                    </div>
                  )}
                  
                  {/* 前端文件分组 */}
                  {groupedFiles.filter(file => file.category === 'frontend').length > 0 && (
                    <div>
                      <div className="flex items-center mb-3">
                        <div className="h-px bg-linear-to-r from-green-500 to-transparent flex-1"></div>
                        <span className="text-xs font-bold text-green-600 uppercase tracking-wider px-3">
                          前端代码
                        </span>
                        <div className="h-px bg-linear-to-l from-green-500 to-transparent flex-1"></div>
                      </div>
                      <div className="space-y-1">
                        {groupedFiles
                          .filter(file => file.category === 'frontend')
                          .map((file) => (
                            <button
                              key={file.fileName}
                              className={`w-full text-left p-3 rounded-lg transition-all duration-200 group ${
                                selectedFile === file.fileName
                                  ? 'bg-green-500 text-white shadow-lg shadow-green-500/25'
                                  : 'bg-white hover:bg-green-50 hover:shadow-md border border-gray-100'
                              }`}
                              onClick={() => setSelectedFile(file.fileName)}
                            >
                              <div className="flex items-center space-x-3">
                                <div className={`p-1.5 rounded-md ${
                                  selectedFile === file.fileName 
                                    ? 'bg-white/20' 
                                    : 'bg-gray-100 group-hover:bg-green-100'
                                }`}>
                                  {file.icon}
                                </div>
                                <span className="text-sm font-medium">{file.label}</span>
                              </div>
                            </button>
                          ))}
                      </div>
                    </div>
                  )}
                  
                  {/* 其他文件分组 */}
                  {groupedFiles.filter(file => file.category === 'other').length > 0 && (
                    <div>
                      <div className="flex items-center mb-3">
                        <div className="h-px bg-linear-to-r from-gray-400 to-transparent flex-1"></div>
                        <span className="text-xs font-bold text-gray-600 uppercase tracking-wider px-3">
                          其他文件
                        </span>
                        <div className="h-px bg-linear-to-l from-gray-400 to-transparent flex-1"></div>
                      </div>
                      <div className="space-y-1">
                        {groupedFiles
                          .filter(file => file.category === 'other')
                          .map((file) => (
                            <button
                              key={file.fileName}
                              className={`w-full text-left p-3 rounded-lg transition-all duration-200 group ${
                                selectedFile === file.fileName
                                  ? 'bg-gray-600 text-white shadow-lg shadow-gray-600/25'
                                  : 'bg-white hover:bg-gray-50 hover:shadow-md border border-gray-100'
                              }`}
                              onClick={() => setSelectedFile(file.fileName)}
                            >
                              <div className="flex items-center space-x-3">
                                <div className={`p-1.5 rounded-md ${
                                  selectedFile === file.fileName 
                                    ? 'bg-white/20' 
                                    : 'bg-gray-100 group-hover:bg-gray-200'
                                }`}>
                                  {file.icon}
                                </div>
                                <span className="text-sm font-medium">{file.label}</span>
                              </div>
                            </button>
                          ))}
                      </div>
                    </div>
                  )}
                </div>
              </ScrollArea>
            </div>

            {/* 右侧代码内容 */}
            <div className="flex-1 flex flex-col bg-white">
              {/* 代码头部 */}
              <div className="p-4 border-b border-gray-200 bg-gray-50/50">
                <div className="flex items-center justify-between">
                  <div className="flex items-center space-x-3">
                    {selectedFile && getFileTypeInfo(selectedFile).icon}
                    <div className="flex items-center space-x-2">
                      <h3 className="text-sm font-semibold text-gray-900">
                        {selectedFile ? getFileTypeInfo(selectedFile).label : '请选择文件'}
                      </h3>
                      {selectedFile && (
                        <span className="text-xs text-gray-500">- {selectedFile}</span>
                      )}
                    </div>
                  </div>
                  {selectedFile && (
                    <Badge 
                      variant="outline" 
                      className={`text-xs ${
                        getFileTypeInfo(selectedFile).category === 'backend' ? 'border-blue-200 text-blue-700 bg-blue-50' :
                        getFileTypeInfo(selectedFile).category === 'frontend' ? 'border-green-200 text-green-700 bg-green-50' :
                        'border-gray-200 text-gray-700 bg-gray-50'
                      }`}
                    >
                      {getFileTypeInfo(selectedFile).category === 'backend' ? '后端' : 
                       getFileTypeInfo(selectedFile).category === 'frontend' ? '前端' : '其他'}
                    </Badge>
                  )}
                </div>
              </div>
              
              {/* 代码编辑器 */}
              <div className="flex-1 overflow-hidden">
                <MonacoEditor
                  height="100%"
                  language={getLanguage(selectedFile)}
                  value={previewData[selectedFile] || ''}
                  options={{
                    readOnly: true,
                    minimap: { enabled: true },
                    scrollBeyondLastLine: false,
                    fontSize: 14,
                    lineNumbers: 'on',
                    wordWrap: 'on',
                    automaticLayout: true,
                    theme: 'vs',
                    folding: true,
                    renderLineHighlight: 'line',
                    scrollbar: {
                      vertical: 'visible',
                      horizontal: 'visible',
                      verticalScrollbarSize: 12,
                      horizontalScrollbarSize: 12,
                    },
                  }}
                />
              </div>
            </div>
          </>
        ) : (
          <div className="flex-1 flex items-center justify-center">
            <div className="text-center text-gray-500">
              <FileText className="h-12 w-12 mx-auto mb-4 opacity-50" />
              <p className="text-lg font-medium mb-2">暂无预览数据</p>
              <p className="text-sm">请点击刷新预览按钮重新生成</p>
            </div>
          </div>
        )}
      </div>
      
      {/* 代码生成配置对话框 */}
      <CodeGeneratorConfigDialog
        open={isGeneratorOpen}
        onOpenChange={setIsGeneratorOpen}
        tableConfig={tableName ? { 
          id: parseInt(configId || '0'), 
          tableName: tableName,
          tableComment: '',
          moduleName: '',
          packageName: '',
          className: '',
          functionName: '',
          created: '',
          updated: '',
          version: 0
        } : undefined}
        onGenerate={handleGenerate}
      />
    </div>
  )
}