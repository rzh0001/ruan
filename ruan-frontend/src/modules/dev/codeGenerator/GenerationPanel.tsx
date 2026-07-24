'use client'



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
  onGenerationComplete?: (result: any) => void
}

/**
 * 代码生成面板
 */
export function GenerationPanel({ 
  configId, 
  tableName, 
  moduleName, 
  batchMode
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
        <div className="border-2 border-dashed border-gray-200 rounded-lg p-8 text-center">
          <p className="text-gray-400 mb-2">代码生成功能</p>
          <p className="text-sm text-gray-400">依赖后端代码生成器接口，待对接</p>
        </div>
      </div>
    </div>
  )
}