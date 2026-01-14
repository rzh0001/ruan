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
import type { GeneratedFile } from './types'

// 动态导入Monaco Editor以避免SSR问题
const MonacoEditor = dynamic(() => import('@monaco-editor/react'), {
  ssr: false,
  loading: () => <div className="h-full flex items-center justify-center">加载编辑器中...</div>
})

// 文件树节点类型
interface FileTreeNode {
  name: string
  path: string
  type: 'file' | 'folder'
  children?: FileTreeNode[]
  file?: GeneratedFile
  level: number
}

export function CodePreviewPage() {
  const searchParams = useSearchParams()
  const configId = searchParams.get('configId')
  const tableName = searchParams.get('tableName')
  
  const [previewData, setPreviewData] = useState<GeneratedFile[]>([])
  const [loading, setLoading] = useState(false)
  const [selectedFile, setSelectedFile] = useState<GeneratedFile | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [fileTree, setFileTree] = useState<FileTreeNode[]>([])
  
  // 代码生成对话框状态
  const [isGeneratorOpen, setIsGeneratorOpen] = useState(false)

  // 构建文件树（智能合并目录）
  const buildFileTree = (files: GeneratedFile[]): FileTreeNode[] => {
    const root: Record<string, any> = {}

    files.forEach(file => {
      const pathParts = file.filePath.split(/[/\\]/).filter(p => p)
      let currentLevel = root

      pathParts.forEach((part, index) => {
        if (!currentLevel[part]) {
          const isFile = index === pathParts.length - 1
          currentLevel[part] = {
            name: part,
            path: pathParts.slice(0, index + 1).join('/'),
            type: isFile ? 'file' : 'folder',
            children: isFile ? undefined : {},
            file: isFile ? file : undefined,
            level: index,
            fullPath: pathParts.slice(0, index + 1).join('/')
          }
        }
        if (index < pathParts.length - 1) {
          if (!currentLevel[part].children) {
            currentLevel[part].children = {}
          }
          currentLevel = currentLevel[part].children
        }
      })
    })

    // 转换为数组并排序，同时智能合并目录
    const convertToArray = (obj: Record<string, any>, level: number = 0, parentPath: string = ''): FileTreeNode[] => {
      return Object.values(obj)
        .map(node => {
          let currentNode = node
          let mergedParts: string[] = [node.name]
          let separator = '/'
          
          // 第一阶段：合并 src/main/java 这样的标准目录路径
          if (node.name === 'src' && 
              currentNode.children && 
              Object.keys(currentNode.children).length === 1 &&
              currentNode.children['main']) {
            while (
              currentNode.type === 'folder' && 
              currentNode.children && 
              Object.keys(currentNode.children).length === 1
            ) {
              const childKey = Object.keys(currentNode.children)[0]
              const childNode = currentNode.children[childKey]
              
              if (childNode.type === 'file') break
              
              // 只合并 src, main, java
              if (!['main', 'java'].includes(childNode.name)) {
                break
              }
              
              mergedParts.push(childNode.name)
              currentNode = childNode
            }
          }
          
          // 第二阶段：合并 com.ruanzh.xxx 这样的包名路径
          // 只在 java 目录下才合并包名
          else if (parentPath.includes('/java') && 
                   node.name === 'com' &&
                   /^[a-z]+$/.test(node.name) && 
                   node.name.length <= 10) {
            separator = '.'
            while (
              currentNode.type === 'folder' && 
              currentNode.children && 
              Object.keys(currentNode.children).length === 1
            ) {
              const childKey = Object.keys(currentNode.children)[0]
              const childNode = currentNode.children[childKey]
              
              if (childNode.type === 'file') break
              
              // 只合并小写字母的包名
              if (!/^[a-z]+$/.test(childNode.name) || childNode.name.length > 10) {
                break
              }
              
              mergedParts.push(childNode.name)
              currentNode = childNode
            }
          }
          
          const mergedName = mergedParts.join(separator)
          const newPath = parentPath ? `${parentPath}/${mergedName}` : mergedName
          
          return {
            name: mergedName,
            path: currentNode.path,
            type: node.type,
            level,
            children: currentNode.children && node.type === 'folder' 
              ? convertToArray(currentNode.children, level + 1, newPath) 
              : undefined,
            file: node.file
          }
        })
        .sort((a, b) => {
          // 文件夹排在前面
          if (a.type !== b.type) {
            return a.type === 'folder' ? -1 : 1
          }
          return a.name.localeCompare(b.name)
        })
    }

    return convertToArray(root)
  }

  // 加载预览数据
  const loadPreview = async () => {
    if (!configId) {
      setError('缺少配置ID参数')
      return
    }

    try {
      setLoading(true)
      setError(null)
      
      const response = await generationApi.previewCodeWithPath(parseInt(configId), {
        genEntity: true,
        genController: true,
        genService: true,
        genMapper: true,
        genDto: true,
        genFrontend: true,
        overwrite: false,
      })
      
      setPreviewData(response.data)
      
      // 构建文件树
      const tree = buildFileTree(response.data)
      setFileTree(tree)
      
      // 默认选择第一个文件
      if (response.data.length > 0 && !selectedFile) {
        setSelectedFile(response.data[0])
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
        overwrite: true,
      })
      
      if (response.data.success) {
        toast.success(`代码生成成功：${response.data.tableName || tableName}`)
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

  // 获取文件类型信息（参考 IntelliJ IDEA 和 VS Code 图标风格）
  const getFileTypeInfo = (fileName: string) => {
    if (fileName.endsWith('.java')) {
      // 接口文件 - 绿色 I
      if (fileName.includes('Service') && !fileName.includes('ServiceImpl')) {
        return { 
          icon: (
            <span className="inline-flex items-center justify-center w-4 h-4 rounded-full bg-green-100 border border-green-400 text-green-700 text-[10px] font-bold">
              I
            </span>
          ), 
          color: 'text-green-700' 
        }
      }
      if (fileName.includes('Mapper')) {
        return { 
          icon: (
            <span className="inline-flex items-center justify-center w-4 h-4 rounded-full bg-green-100 border border-green-400 text-green-700 text-[10px] font-bold">
              I
            </span>
          ), 
          color: 'text-green-700' 
        }
      }
      
      // 类文件 - 蓝色 C
      if (fileName.includes('Controller')) {
        return { 
          icon: (
            <span className="inline-flex items-center justify-center w-4 h-4 rounded-full bg-blue-100 border border-blue-400 text-blue-700 text-[10px] font-bold">
              C
            </span>
          ), 
          color: 'text-blue-700' 
        }
      }
      if (fileName.includes('ServiceImpl')) {
        return { 
          icon: (
            <span className="inline-flex items-center justify-center w-4 h-4 rounded-full bg-blue-100 border border-blue-400 text-blue-700 text-[10px] font-bold">
              C
            </span>
          ), 
          color: 'text-blue-700' 
        }
      }
      if (fileName.includes('Dto')) {
        return { 
          icon: (
            <span className="inline-flex items-center justify-center w-4 h-4 rounded-full bg-blue-100 border border-blue-400 text-blue-700 text-[10px] font-bold">
              C
            </span>
          ), 
          color: 'text-blue-700' 
        }
      }
      
      // 其他 Java 类文件 - 蓝色 C
      return { 
        icon: (
          <span className="inline-flex items-center justify-center w-4 h-4 rounded-full bg-blue-100 border border-blue-400 text-blue-700 text-[10px] font-bold">
            C
          </span>
        ), 
        color: 'text-blue-700' 
      }
    }
    
    // TypeScript/React 文件 - 参考 VS Code 图标
    if (fileName.endsWith('.tsx')) {
      // React 组件文件 - 蓝色 React 图标
      return { 
        icon: (
          <svg className="w-4 h-4" viewBox="0 0 24 24" fill="none">
            <circle cx="12" cy="12" r="2" fill="#61DAFB"/>
            <ellipse cx="12" cy="12" rx="8" ry="3" stroke="#61DAFB" strokeWidth="1.5" fill="none"/>
            <ellipse cx="12" cy="12" rx="8" ry="3" stroke="#61DAFB" strokeWidth="1.5" fill="none" transform="rotate(60 12 12)"/>
            <ellipse cx="12" cy="12" rx="8" ry="3" stroke="#61DAFB" strokeWidth="1.5" fill="none" transform="rotate(120 12 12)"/>
          </svg>
        ), 
        color: 'text-cyan-500' 
      }
    }
    
    if (fileName.endsWith('.ts')) {
      // TypeScript 文件 - TS 标识
      return { 
        icon: (
          <span className="inline-flex items-center justify-center w-4 h-4 rounded bg-blue-600 text-white text-[9px] font-bold">
            TS
          </span>
        ), 
        color: 'text-blue-600' 
      }
    }
    
    if (fileName.endsWith('.sql')) {
      return { icon: <Database className="h-3.5 w-3.5 text-blue-800" />, color: 'text-blue-800' }
    }
    if (fileName.endsWith('.xml')) {
      return { icon: <FileText className="h-3.5 w-3.5 text-purple-600" />, color: 'text-purple-600' }
    }
    if (fileName.endsWith('.json')) {
      return { icon: <FileText className="h-3.5 w-3.5 text-green-600" />, color: 'text-green-600' }
    }
    
    return { icon: <FileText className="h-3.5 w-3.5 text-gray-600" />, color: 'text-gray-600' }
  }

  // 渲染文件树节点（使用树形线条）
  const renderTreeNode = (nodes: FileTreeNode[], isLast: boolean[] = []): React.ReactNode => {
    return nodes.map((node, index) => {
      const isLastNode = index === nodes.length - 1
      const newIsLast = [...isLast, isLastNode]
      const isSelected = selectedFile?.fileName === node.file?.fileName

      return (
        <div key={node.path}>
          <div
            className={`flex items-center py-0.5 px-2 rounded font-mono transition-colors ${
              node.type === 'file' ? 'cursor-pointer hover:bg-gray-100' : ''
            } ${isSelected ? 'bg-blue-50 border-l-2 border-blue-500' : ''}`}
            onClick={() => node.file && setSelectedFile(node.file)}
          >
            {/* 绘制树形线条 */}
            <span className="flex items-center text-gray-500 select-none text-sm font-bold">
              {isLast.map((last, i) => (
                <span key={i} className="inline-block w-4">
                  {last ? ' ' : '│'}
                </span>
              ))}
              <span className="inline-block w-4">
                {isLastNode ? '└' : '├'}
              </span>
              <span className="inline-block w-2">─</span>
            </span>
            
            {/* 文件/文件夹图标和名称 */}
            {node.type === 'folder' ? (
              <span className="flex items-center gap-1.5 text-amber-700 font-semibold text-xs">
                <span className="text-sm">📁</span>
                <span className="break-all">{node.name}</span>
              </span>
            ) : (
              <span className="flex items-center gap-1.5 text-xs">
                {getFileTypeInfo(node.name).icon}
                <span className={`break-all ${isSelected ? 'text-blue-700 font-medium' : 'text-gray-700'}`}>
                  {node.name}
                </span>
              </span>
            )}
          </div>
          
          {/* 递归渲染子节点 */}
          {node.children && node.children.length > 0 && (
            <div>
              {renderTreeNode(node.children, newIsLast)}
            </div>
          )}
        </div>
      )
    })
  }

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
              {previewData.length > 0 && (
                <Badge variant="default">{previewData.length} 个文件</Badge>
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
        ) : previewData && fileTree.length > 0 ? (
          <>
            {/* 左侧文件树 */}
            <div className="w-96 border-r border-gray-200 bg-gray-50">
              <ScrollArea className="h-full">
                <div className="p-3">
                  {renderTreeNode(fileTree)}
                </div>
              </ScrollArea>
            </div>

            {/* 右侧代码内容 */}
            <div className="flex-1 flex flex-col bg-white min-h-0">
              {/* 代码头部 */}
              <div className="shrink-0 p-4 border-b border-gray-200 bg-gray-50/50">
                <div className="flex items-center justify-between">
                  <div className="flex items-center space-x-3">
                    {selectedFile && getFileTypeInfo(selectedFile.fileName).icon}
                    <div>
                      <h3 className="text-sm font-semibold text-gray-900">
                        {selectedFile?.fileName || '请选择文件'}
                      </h3>
                      {selectedFile && (
                        <p className="text-xs text-gray-500 mt-0.5 font-mono">
                          {selectedFile.filePath}
                        </p>
                      )}
                    </div>
                  </div>
                  {selectedFile && (
                    <Badge variant="outline" className="text-xs">
                      {selectedFile.fileType}
                    </Badge>
                  )}
                </div>
              </div>
              
              {/* 代码编辑器 */}
              <div className="flex-1 min-h-0">
                {selectedFile ? (
                  <MonacoEditor
                    height="100%"
                    language={getLanguage(selectedFile.fileName)}
                    value={selectedFile.content}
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
                ) : (
                  <div className="h-full flex items-center justify-center text-gray-500">
                    <div className="text-center">
                      <FileText className="h-12 w-12 mx-auto mb-4 opacity-50" />
                      <p>请从左侧选择一个文件</p>
                    </div>
                  </div>
                )}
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
