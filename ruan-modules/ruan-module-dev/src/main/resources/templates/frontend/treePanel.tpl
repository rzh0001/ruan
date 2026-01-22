'use client'

import { useState } from 'react'
import { ChevronRight, ChevronDown, Folder, FileText, Settings, Plus, Edit, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { use#(frontendComponentName)Tree } from './#(frontendEntityName).hooks'
import type { #(entityClassName)TreeVO } from './#(frontendEntityName).types'

interface #(frontendComponentName)TreePanelProps {
  selected#(frontendComponentName)Id?: number | null
  onNodeSelect?: (#(frontendEntityName)Id: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (#(frontendEntityName): any) => void
  onDelete?: (#(frontendEntityName): any) => void
}

interface #(frontendComponentName)TreeNodeProps {
  #(frontendEntityName): #(entityClassName)TreeVO
  level: number
  selected#(frontendComponentName)Id?: number | null
  onNodeSelect?: (#(frontendEntityName)Id: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (#(frontendEntityName): any) => void
  onDelete?: (#(frontendEntityName): any) => void
}

function #(frontendComponentName)TreeNode({ 
  #(frontendEntityName), 
  level, 
  selected#(frontendComponentName)Id, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: #(frontendComponentName)TreeNodeProps) {
  const [isExpanded, setIsExpanded] = useState(true)
  const hasChildren = #(frontendEntityName).children && #(frontendEntityName).children.length > 0
  const isSelected = selected#(frontendComponentName)Id === #(frontendEntityName).id

  const handleToggle = () => {
    if (hasChildren) {
      setIsExpanded(!isExpanded)
    }
  }

  const handleSelect = () => {
    onNodeSelect?.(#(frontendEntityName).id)
  }

  const getStatusColor = () => {
    return #(frontendEntityName).status === 1 ? 'text-gray-900' : 'text-gray-400'
  }

  // 转换TreeVO为普通对象供编辑使用
  const convertToEditable#(frontendComponentName) = () => ({
    id: #(frontendEntityName).id,
    name: #(frontendEntityName).name,
    parentId: #(frontendEntityName).parentId,
    status: #(frontendEntityName).status,
#for(column : table.columns)
#if(column.name != 'id' && column.name != 'parent_id' && column.name != 'status' && column.name != 'created' && column.name != 'updated' && column.name != 'created_by' && column.name != 'updated_by' && column.name != 'version')
    #(column.property): #(frontendEntityName).#(column.property),
#end
#end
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

        {/* #(tableComment)图标 */}
        <div className="flex-shrink-0">
          <Folder className="w-4 h-4 text-blue-500" />
        </div>

        {/* #(tableComment)名称 - 确保有足够空间显示 */}
        <div 
          className={cn('flex-1 text-sm min-w-0 mr-2', getStatusColor())}
          onClick={handleSelect}
          title={#(frontendEntityName).name}
        >
          <div className="truncate">
            {#(frontendEntityName).name}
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
                  onAdd(#(frontendEntityName).id)
                }}
                title="添加子#(tableComment)"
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
                  onEdit(convertToEditable#(frontendComponentName)())
                }}
                title="编辑#(tableComment)"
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
                  onDelete(convertToEditable#(frontendComponentName)())
                }}
                title="删除#(tableComment)"
              >
                <Trash2 className="w-3 h-3" />
              </Button>
            )}
          </div>
        </div>
      </div>

      {/* 子#(tableComment) */}
      {hasChildren && isExpanded && (
        <div>
          {#(frontendEntityName).children!.map((child) => (
            <#(frontendComponentName)TreeNode
              key={child.id}
              #(frontendEntityName)={child}
              level={level + 1}
              selected#(frontendComponentName)Id={selected#(frontendComponentName)Id}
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

export function #(frontendComponentName)TreePanel({ 
  selected#(frontendComponentName)Id, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: #(frontendComponentName)TreePanelProps) {
  const { data: treeResponse, isLoading: loading, error } = use#(frontendComponentName)Tree()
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
        <div className="mb-2">暂无#(tableComment)数据</div>
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* #(tableComment)树 - 确保树内容不超出容器 */}
      <div className="flex-1 min-h-0 overflow-auto p-2">
        {treeData.map((#(frontendEntityName)) => (
          <#(frontendComponentName)TreeNode
            key={#(frontendEntityName).id}
            #(frontendEntityName)={#(frontendEntityName)}
            level={0}
            selected#(frontendComponentName)Id={selected#(frontendComponentName)Id}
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