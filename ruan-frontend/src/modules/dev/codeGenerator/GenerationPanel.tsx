'use client'

import { GenerationResult, BatchGenerationResult } from './types'

interface GenerationPanelProps {
  /** 配置ID */
  configId: number
  /** 表名 */
  tableName: string
  /** 模块名称 */
  moduleName?: string
  /** 批量模式 */
  batchMode: boolean
  /** 生成完成回调 */
  onGenerationComplete: (result: GenerationResult | BatchGenerationResult) => void
}

/**
 * 代码生成面板
 */
export function GenerationPanel({ 
  configId, 
  tableName, 
  moduleName, 
  batchMode, 
  onGenerationComplete 
}: GenerationPanelProps) {
  return (
    <div className="bg-white rounded-lg shadow p-6">
      <h3 className="text-lg font-medium text-gray-900 mb-4">代码生成</h3>
      <div className="space-y-4">
        <div className="text-sm text-gray-600">
          <p>配置ID: {configId}</p>
          <p>表名: {tableName}</p>
          {moduleName && <p>模块: {moduleName}</p>}
          <p>模式: {batchMode ? '批量生成' : '单个生成'}</p>
        </div>
        <p className="text-gray-600">代码生成功能正在开发中...</p>
      </div>
    </div>
  )
}