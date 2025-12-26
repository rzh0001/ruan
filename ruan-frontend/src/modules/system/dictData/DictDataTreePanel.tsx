'use client'

import { useState } from 'react'
import { ChevronRight, ChevronDown, Folder, FileText, Settings, Plus, Edit, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { useDictDataTree } from './dictData.hooks'
import type { SysDictDataTreeVO } from './dictData.types'

interface DictDataTreePanelProps {
  dictType?: string | null // 添加字典类型参数
  selectedDictDataId?: number | null
  onNodeSelect?: (dictDataId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (dictData: any) => void
  onDelete?: (dictData: any) => void
}

interface DictDataTreeNodeProps {
  dictData: SysDictDataTreeVO
  level: number
  selectedDictDataId?: number | null
  onNodeSelect?: (dictDataId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (dictData: any) => void
  onDelete?: (dictData: any) => void
}

function DictDataTreeNode({ 
  dictData, 
  level, 
  selectedDictDataId, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: DictDataTreeNodeProps) {
  const [isExpanded, setIsExpanded] = useState(true)
  const hasChildren = dictData.children && dictData.children.length > 0
  const isSelected = selectedDictDataId === dictData.id

  const handleToggle = () => {
    if (hasChildren) {
      setIsExpanded(!isExpanded)
    }
  }

  const handleSelect = () => {
    onNodeSelect?.(dictData.id)
  }

  const getStatusColor = () => {
    return dictData.status === 1 ? 'text-gray-900' : 'text-gray-400'
  }

  // 转换TreeVO为普通对象供编辑使用
  const convertToEditableDictData = () => ({
    id: dictData.id,
    name: dictData.name,
    parentId: dictData.parentId,
    status: dictData.status,
    dictType: dictData.dictType,
    dictLabel: dictData.dictLabel,
    dictValue: dictData.dictValue,
    levelPath: dictData.levelPath,
    sortOrder: dictData.sortOrder,
    cssClass: dictData.cssClass,
    listClass: dictData.listClass,
    isDefault: dictData.isDefault,
    remark: dictData.remark,
  })

  return (
    <div>
      <div
        className={cn(
          'flex items-center gap-2 py-1.5 px-2 rounded cursor-pointer hover:bg-gray-50 group min-w-0',
          isSelected && 'bg-blue-50 border border-blue-200'
        )}
        style={{ paddingLeft: `${level * 16 + 8}px` }}
      >
        {/* 展开/收起按钮 */}
        <div className="w-4 h-4 flex items-center justify-center flex-shrink-0">
          {hasChildren ? (
            <Button
              variant="ghost"
              size="sm"
              className="w-4 h-4 p-0 hover:bg-transparent"
              onClick={handleToggle}
            >
              {isExpanded ? (
                <ChevronDown className="w-3 h-3" />
              ) : (
                <ChevronRight className="w-3 h-3" />
              )}
            </Button>
          ) : null}
        </div>

        {/* 字典数据图标 */}
        <div className="flex-shrink-0">
          <Folder className="w-4 h-4 text-blue-500" />
        </div>

        {/* 字典数据标签和值 - 确保有足够空间显示 */}
        <div 
          className={cn('flex-1 text-sm min-w-0 mr-2', getStatusColor())}
          onClick={handleSelect}
          title={`${dictData.dictLabel || dictData.name} (${dictData.dictValue || ''})`}
        >
          <div className="truncate">
            <span className="font-medium">{dictData.dictLabel || dictData.name}</span>
            {dictData.dictValue && (
              <span className="text-gray-500 ml-2">({dictData.dictValue})</span>
            )}
          </div>
        </div>

        {/* 操作按钮 */}
        <div className="flex-shrink-0 opacity-0 group-hover:opacity-100 transition-opacity">
          <div className="flex items-center gap-1">
            {onAdd && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-green-600 hover:text-green-700 hover:bg-green-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onAdd(dictData.id)
                }}
                title="添加子字典数据"
              >
                <Plus className="w-3 h-3" />
              </Button>
            )}
            {onEdit && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-blue-600 hover:text-blue-700 hover:bg-blue-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onEdit(convertToEditableDictData())
                }}
                title="编辑字典数据"
              >
                <Edit className="w-3 h-3" />
              </Button>
            )}
            {onDelete && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-red-600 hover:text-red-700 hover:bg-red-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onDelete(convertToEditableDictData())
                }}
                title="删除字典数据"
              >
                <Trash2 className="w-3 h-3" />
              </Button>
            )}
          </div>
        </div>
      </div>

      {/* 子字典数据 */}
      {hasChildren && isExpanded && (
        <div>
          {dictData.children!.map((child) => (
            <DictDataTreeNode
              key={child.id}
              dictData={child}
              level={level + 1}
              selectedDictDataId={selectedDictDataId}
              onNodeSelect={onNodeSelect}
              onAdd={onAdd}
              onEdit={onEdit}
              onDelete={onDelete}
            />
          ))}
        </div>
      )}
    </div>
  )
}

export function DictDataTreePanel({ 
  dictType, // 接收字典类型参数
  selectedDictDataId, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: DictDataTreePanelProps) {
  const { data: treeResponse, isLoading: loading, error } = useDictDataTree(dictType)
  const treeData = treeResponse?.data || []

  if (loading) {
    return (
      <div className="p-4 text-center text-gray-500">
        <div className="animate-spin w-6 h-6 border-2 border-blue-500 border-t-transparent rounded-full mx-auto mb-2"></div>
        加载中...
      </div>
    )
  }

  if (error) {
    return (
      <div className="p-4 text-center text-red-500">
        <div className="mb-2">加载失败</div>
        <div className="text-sm text-gray-500">{error.message}</div>
      </div>
    )
  }

  if (!treeData || treeData.length === 0) {
    return (
      <div className="p-4 text-center text-gray-500">
        <div className="mb-2">
          {dictType ? `暂无 ${dictType} 字典数据` : '暂无字典数据'}
        </div>
        {onAdd && (
          <Button
            variant="outline"
            size="sm"
            onClick={() => onAdd(0)}
            className="mt-2"
          >
            <Plus className="w-4 h-4 mr-1" />
            添加数据
          </Button>
        )}
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col">
      {/* 字典数据树 - 确保树内容不超出容器 */}
      <div className="flex-1 min-h-0 overflow-auto p-2">
        {treeData.map((dictData) => (
          <DictDataTreeNode
            key={dictData.id}
            dictData={dictData}
            level={0}
            selectedDictDataId={selectedDictDataId}
            onNodeSelect={onNodeSelect}
            onAdd={onAdd}
            onEdit={onEdit}
            onDelete={onDelete}
          />
        ))}
      </div>
    </div>
  )
}