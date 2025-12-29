'use client'

import React, { useState } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Progress } from '@/components/ui/progress'
import { Separator } from '@/components/ui/separator'
import { 
  Play, 
  Download, 
  Settings, 
  CheckCircle, 
  AlertCircle,
  FileText,
  Code,
  Database,
  Folder
} from 'lucide-react'
import { toast } from 'sonner'
import { useGenerateCode, useDownloadCode } from '../hooks/useGenerator'

import type { 
  CodeGenConfig, 
  GenerationOptions,
  GenerationResult
} from '../types'

interface GenerationPanelProps {
  /** 表配置 */
  config: CodeGenConfig
  /** 生成回调 */
  onGenerate: (options: GenerationOptions) => void
  /** 加载状态 */
  loading?: boolean
}

/**
 * 代码生成面板组件
 * 提供代码生成选项配置和执行功能
 */
export function GenerationPanel({ config, onGenerate, loading = false }: GenerationPanelProps) {
  // 状态管理
  const [generationOptions, setGenerationOptions] = useState<GenerationOptions>({
    genEntity: (config.genEntity || 0) === 1,
    genController: (config.genController || 0) === 1,
    genService: (config.genService || 0) === 1,
    genMapper: (config.genMapper || 0) === 1,
    genDto: (config.genDto || 0) === 1,
    genVo: (config.genVo || 0) === 1,
    genFrontend: (config.genFrontend || 0) === 1,
  })
  const [generationResult, setGenerationResult] = useState<GenerationResult | null>(null)

  // API Hooks
  const generateCodeMutation = useGenerateCode()
  const downloadCodeMutation = useDownloadCode()

  // 处理生成选项变更
  const handleOptionChange = (option: keyof GenerationOptions, value: boolean) => {
    setGenerationOptions(prev => ({
      ...prev,
      [option]: value,
    }))
  }

  // 处理代码生成
  const handleGenerate = async () => {
    try {
      const response = await generateCodeMutation.mutateAsync({
        configId: config.id,
        options: generationOptions,
      })
      const result = response.data || response
      setGenerationResult(result)
      onGenerate(generationOptions)
    } catch (error) {
      console.error('代码生成失败:', error)
    }
  }

  // 处理代码下载
  const handleDownload = async () => {
    try {
      await downloadCodeMutation.mutateAsync({
        configId: config.id,
        options: generationOptions,
      })
    } catch (error) {
      console.error('代码下载失败:', error)
    }
  }

  // 全选/全不选
  const handleSelectAll = (selected: boolean) => {
    setGenerationOptions({
      genEntity: selected,
      genController: selected,
      genService: selected,
      genMapper: selected,
      genDto: selected,
      genVo: selected,
      genFrontend: selected,
    })
  }

  // 计算选中的选项数量
  const selectedCount = Object.values(generationOptions).filter(Boolean).length
  const totalCount = Object.keys(generationOptions).length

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
              <Badge variant="secondary">
                已选择 {selectedCount}/{totalCount}
              </Badge>
              <Button
                variant="outline"
                size="sm"
                onClick={() => handleSelectAll(selectedCount < totalCount)}
              >
                {selectedCount < totalCount ? '全选' : '全不选'}
              </Button>
            </div>
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-6">
          {/* 后端代码选项 */}
          <div>
            <h4 className="font-medium text-sm text-gray-700 mb-3 flex items-center">
              <Database className="mr-2 h-4 w-4" />
              后端代码
            </h4>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">实体类 (Entity)</label>
                  <p className="text-xs text-gray-500">数据库表对应的实体类</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genEntity}
                  onChange={(e) => handleOptionChange('genEntity', e.target.checked)}
                  className="rounded"
                />
              </div>
              
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">控制器 (Controller)</label>
                  <p className="text-xs text-gray-500">REST API接口控制器</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genController}
                  onChange={(e) => handleOptionChange('genController', e.target.checked)}
                  className="rounded"
                />
              </div>
              
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">服务层 (Service)</label>
                  <p className="text-xs text-gray-500">业务逻辑服务层</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genService}
                  onChange={(e) => handleOptionChange('genService', e.target.checked)}
                  className="rounded"
                />
              </div>
              
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">数据访问层 (Mapper)</label>
                  <p className="text-xs text-gray-500">MyBatis数据访问接口</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genMapper}
                  onChange={(e) => handleOptionChange('genMapper', e.target.checked)}
                  className="rounded"
                />
              </div>
            </div>
          </div>

          <Separator />

          {/* 数据传输对象选项 */}
          <div>
            <h4 className="font-medium text-sm text-gray-700 mb-3 flex items-center">
              <FileText className="mr-2 h-4 w-4" />
              数据传输对象
            </h4>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">DTO类</label>
                  <p className="text-xs text-gray-500">数据传输对象，用于API参数</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genDto}
                  onChange={(e) => handleOptionChange('genDto', e.target.checked)}
                  className="rounded"
                />
              </div>
              
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">VO类</label>
                  <p className="text-xs text-gray-500">视图对象，用于数据展示</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genVo}
                  onChange={(e) => handleOptionChange('genVo', e.target.checked)}
                  className="rounded"
                />
              </div>
            </div>
          </div>

          <Separator />

          {/* 前端代码选项 */}
          <div>
            <h4 className="font-medium text-sm text-gray-700 mb-3 flex items-center">
              <Code className="mr-2 h-4 w-4" />
              前端代码
            </h4>
            <div className="grid grid-cols-1 gap-4">
              <div className="flex items-center justify-between p-3 border rounded-lg">
                <div>
                  <label className="font-medium text-sm">前端代码</label>
                  <p className="text-xs text-gray-500">React组件、API服务、类型定义等</p>
                </div>
                <input
                  type="checkbox"
                  checked={generationOptions.genFrontend}
                  onChange={(e) => handleOptionChange('genFrontend', e.target.checked)}
                  className="rounded"
                />
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* 生成操作 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center">
            <Play className="mr-2 h-5 w-5" />
            代码生成
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {/* 配置信息摘要 */}
          <div className="bg-gray-50 p-4 rounded-lg">
            <h4 className="font-medium text-sm mb-2">配置摘要</h4>
            <div className="grid grid-cols-2 gap-4 text-sm">
              <div>
                <span className="text-gray-600">表名:</span>
                <span className="ml-2 font-mono">{config.tableName}</span>
              </div>
              <div>
                <span className="text-gray-600">类名:</span>
                <span className="ml-2">{config.className}</span>
              </div>
              <div>
                <span className="text-gray-600">模块:</span>
                <span className="ml-2">{config.moduleName}</span>
              </div>
              <div>
                <span className="text-gray-600">功能:</span>
                <span className="ml-2">{config.functionName}</span>
              </div>
            </div>
          </div>

          {/* 生成按钮 */}
          <div className="flex items-center justify-between">
            <div className="text-sm text-gray-600">
              {selectedCount === 0 ? (
                <span className="text-orange-600">请至少选择一个生成选项</span>
              ) : (
                <span>将生成 {selectedCount} 类代码文件</span>
              )}
            </div>
            <div className="flex space-x-2">
              <Button
                variant="outline"
                onClick={handleDownload}
                disabled={downloadCodeMutation.isPending || selectedCount === 0}
              >
                <Download className="h-4 w-4 mr-2" />
                {downloadCodeMutation.isPending ? '下载中...' : '下载代码'}
              </Button>
              <Button
                onClick={handleGenerate}
                disabled={generateCodeMutation.isPending || selectedCount === 0}
              >
                <Play className="h-4 w-4 mr-2" />
                {generateCodeMutation.isPending ? '生成中...' : '生成代码'}
              </Button>
            </div>
          </div>

          {/* 生成进度 */}
          {generateCodeMutation.isPending && (
            <div className="space-y-2">
              <div className="flex items-center justify-between text-sm">
                <span>正在生成代码...</span>
                <span>请稍候</span>
              </div>
              <Progress value={undefined} className="w-full" />
            </div>
          )}

          {/* 生成结果 */}
          {generationResult && (
            <div className="space-y-2">
              {generationResult.success ? (
                <div className="flex items-center text-green-600">
                  <CheckCircle className="h-4 w-4 mr-2" />
                  <span className="text-sm">
                    代码生成成功！共生成 {generationResult.files?.length || 0} 个文件
                  </span>
                </div>
              ) : (
                <div className="flex items-center text-red-600">
                  <AlertCircle className="h-4 w-4 mr-2" />
                  <span className="text-sm">
                    代码生成失败：{generationResult.message || '未知错误'}
                  </span>
                </div>
              )}
            </div>
          )}
        </CardContent>
      </Card>

      {/* 路径配置提示 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center">
            <Folder className="mr-2 h-5 w-5" />
            生成路径
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-3 text-sm">
            <div className="flex items-center justify-between">
              <span className="text-gray-600">后端代码路径:</span>
              <code className="bg-gray-100 px-2 py-1 rounded text-xs">
                {config.backendPath || '使用默认路径'}
              </code>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-gray-600">前端代码路径:</span>
              <code className="bg-gray-100 px-2 py-1 rounded text-xs">
                {config.frontendPath || '使用默认路径'}
              </code>
            </div>
            <p className="text-xs text-gray-500 mt-2">
              如需修改生成路径，请在"基础配置"页面中设置
            </p>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}