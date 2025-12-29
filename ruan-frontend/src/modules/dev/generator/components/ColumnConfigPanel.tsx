'use client'

import React, { useState, useMemo } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { 
  Collapsible, 
  CollapsibleContent, 
  CollapsibleTrigger 
} from '@/components/ui/collapsible'
import { ChevronDown, ChevronRight, Settings, Search, Filter } from 'lucide-react'
import { ScrollArea } from '@/components/ui/scroll-area'
import { FieldConfigForm } from './FieldConfigForm'
import type { CodeGenFieldConfig } from '../types'

interface ColumnConfigPanelProps {
  /** 字段配置列表 */
  fieldConfigs: CodeGenFieldConfig[]
  /** 字段配置更新回调 */
  onUpdate: (fieldId: number, updates: Partial<CodeGenFieldConfig>) => void
  /** 是否只读模式 */
  readonly?: boolean
  /** 加载状态 */
  loading?: boolean
}

/**
 * 字段配置面板组件
 * 提供字段列表展示、字段配置表单、分类显示和过滤功能
 */
export function ColumnConfigPanel({
  fieldConfigs,
  onUpdate,
  readonly = false,
  loading = false
}: ColumnConfigPanelProps) {
  const [expandedFields, setExpandedFields] = useState<Set<number>>(new Set())
  const [searchTerm, setSearchTerm] = useState('')
  const [filterType, setFilterType] = useState<'all' | 'query' | 'required' | 'dict' | 'list'>('all')

  // 过滤字段
  const filteredFields = useMemo(() => {
    let filtered = fieldConfigs

    // 按类型过滤
    switch (filterType) {
      case 'query':
        filtered = filtered.filter(field => field.isQueryField === 1)
        break
      case 'required':
        filtered = filtered.filter(field => field.isRequired === 1)
        break
      case 'dict':
        filtered = filtered.filter(field => field.dictCode != null && field.dictCode !== '')
        break
      case 'list':
        filtered = filtered.filter(field => field.isListShow === 1)
        break
      default:
        // 'all' - 不过滤
        break
    }

    // 按搜索词过滤
    if (searchTerm) {
      const term = searchTerm.toLowerCase()
      filtered = filtered.filter(field =>
        field.columnName.toLowerCase().includes(term) ||
        field.fieldLabel.toLowerCase().includes(term) ||
        (field.fieldDescription && field.fieldDescription.toLowerCase().includes(term))
      )
    }

    // 按排序字段排序
    return filtered.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
  }, [fieldConfigs, searchTerm, filterType])

  // 统计不同类型的字段数量
  const fieldStats = useMemo(() => {
    return {
      total: fieldConfigs.length,
      query: fieldConfigs.filter(f => f.isQueryField === 1).length,
      required: fieldConfigs.filter(f => f.isRequired === 1).length,
      dict: fieldConfigs.filter(f => f.dictCode != null && f.dictCode !== '').length,
      list: fieldConfigs.filter(f => f.isListShow === 1).length,
    }
  }, [fieldConfigs])

  // 切换字段展开状态
  const toggleFieldExpanded = (fieldId: number) => {
    const newExpanded = new Set(expandedFields)
    if (newExpanded.has(fieldId)) {
      newExpanded.delete(fieldId)
    } else {
      newExpanded.add(fieldId)
    }
    setExpandedFields(newExpanded)
  }

  // 批量操作
  const handleBatchUpdate = (updates: Partial<CodeGenFieldConfig>) => {
    if (readonly) return
    
    filteredFields.forEach(field => {
      onUpdate(field.id, updates)
    })
  }

  // 展开/收起所有字段
  const handleExpandAll = () => {
    setExpandedFields(new Set(filteredFields.map(f => f.id)))
  }

  const handleCollapseAll = () => {
    setExpandedFields(new Set())
  }

  // 获取字段类型标签颜色
  const getFieldTypeBadgeColor = (field: CodeGenFieldConfig) => {
    if (field.isPrimaryKey === 1) return 'bg-red-100 text-red-800'
    if (field.isRequired === 1) return 'bg-orange-100 text-orange-800'
    if (field.dictCode) return 'bg-blue-100 text-blue-800'
    return 'bg-gray-100 text-gray-800'
  }

  if (loading) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>字段配置</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="flex items-center justify-center py-8">
            <div className="text-gray-500">加载中...</div>
          </div>
        </CardContent>
      </Card>
    )
  }

  return (
    <div className="space-y-4">
      {/* 工具栏 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <span>字段配置</span>
            <div className="flex items-center space-x-2">
              <Button
                variant="outline"
                size="sm"
                onClick={handleExpandAll}
                disabled={readonly}
              >
                展开全部
              </Button>
              
              <Button
                variant="outline"
                size="sm"
                onClick={handleCollapseAll}
                disabled={readonly}
              >
                收起全部
              </Button>
            </div>
          </CardTitle>
        </CardHeader>
        
        <CardContent className="space-y-4">
          {/* 搜索和过滤 */}
          <div className="flex flex-col sm:flex-row gap-4">
            {/* 搜索框 */}
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
              <Input
                placeholder="搜索字段名、标签或描述..."
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                className="pl-10"
              />
            </div>
            
            {/* 类型过滤器 */}
            <div className="flex items-center space-x-2">
              <Filter className="h-4 w-4 text-gray-400" />
              <Select value={filterType} onValueChange={(value: any) => setFilterType(value)}>
                <SelectTrigger className="w-32">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部 ({fieldStats.total})</SelectItem>
                  <SelectItem value="query">查询字段 ({fieldStats.query})</SelectItem>
                  <SelectItem value="required">必填字段 ({fieldStats.required})</SelectItem>
                  <SelectItem value="dict">字典字段 ({fieldStats.dict})</SelectItem>
                  <SelectItem value="list">列表字段 ({fieldStats.list})</SelectItem>
                </SelectContent>
              </Select>
            </div>
          </div>

          {/* 批量操作 */}
          {!readonly && filteredFields.length > 0 && (
            <div className="flex flex-wrap items-center gap-2 p-4 bg-gray-50 rounded-lg">
              <span className="text-sm font-medium text-gray-700">批量操作:</span>
              
              <Button
                variant="outline"
                size="sm"
                onClick={() => handleBatchUpdate({ isQueryField: 1 })}
              >
                设为查询字段
              </Button>
              
              <Button
                variant="outline"
                size="sm"
                onClick={() => handleBatchUpdate({ isRequired: 1 })}
              >
                设为必填
              </Button>
              
              <Button
                variant="outline"
                size="sm"
                onClick={() => handleBatchUpdate({ isListShow: 1 })}
              >
                显示在列表
              </Button>
              
              <Button
                variant="outline"
                size="sm"
                onClick={() => handleBatchUpdate({ isQueryField: 0, isRequired: 0, isListShow: 0 })}
              >
                重置选项
              </Button>
            </div>
          )}
        </CardContent>
      </Card>

      {/* 字段列表 */}
      <div className="space-y-2">
        {filteredFields.length === 0 ? (
          <Card>
            <CardContent className="text-center py-8">
              <div className="text-gray-500">
                {searchTerm || filterType !== 'all' ? '没有找到匹配的字段' : '暂无字段配置'}
              </div>
            </CardContent>
          </Card>
        ) : (
          <ScrollArea className="h-[600px]">
            <div className="space-y-2 pr-4">
              {filteredFields.map(field => (
                <Card key={field.id} className="overflow-hidden">
                  <Collapsible
                    open={expandedFields.has(field.id)}
                    onOpenChange={() => toggleFieldExpanded(field.id)}
                  >
                    <CollapsibleTrigger asChild>
                      <CardHeader className="cursor-pointer hover:bg-gray-50 transition-colors">
                        <div className="flex items-center justify-between">
                          <div className="flex items-center space-x-3">
                            {expandedFields.has(field.id) ? (
                              <ChevronDown className="h-4 w-4 text-gray-400" />
                            ) : (
                              <ChevronRight className="h-4 w-4 text-gray-400" />
                            )}
                            
                            <div className="flex-1 min-w-0">
                              <div className="flex items-center space-x-2 mb-1">
                                <span className="font-medium text-gray-900">
                                  {field.fieldLabel}
                                </span>
                                <code className="text-sm bg-gray-100 px-2 py-1 rounded font-mono">
                                  {field.columnName}
                                </code>
                                <Badge variant="outline" className="text-xs">
                                  {field.javaType}
                                </Badge>
                              </div>
                              
                              {field.fieldDescription && (
                                <p className="text-sm text-gray-600 truncate">
                                  {field.fieldDescription}
                                </p>
                              )}
                              
                              <div className="flex items-center space-x-2 mt-2">
                                {field.isRequired === 1 && (
                                  <Badge variant="destructive" className="text-xs">必填</Badge>
                                )}
                                {field.isQueryField === 1 && (
                                  <Badge variant="secondary" className="text-xs">查询</Badge>
                                )}
                                {field.isListShow === 1 && (
                                  <Badge variant="default" className="text-xs">列表</Badge>
                                )}
                                {field.dictCode && (
                                  <Badge variant="outline" className="text-xs">字典</Badge>
                                )}
                                {field.isPrimaryKey === 1 && (
                                  <Badge className={getFieldTypeBadgeColor(field)} variant="outline">
                                    主键
                                  </Badge>
                                )}
                              </div>
                            </div>
                          </div>
                          
                          <Settings className="h-4 w-4 text-gray-400" />
                        </div>
                      </CardHeader>
                    </CollapsibleTrigger>
                    
                    <CollapsibleContent>
                      <CardContent className="pt-0">
                        <FieldConfigForm
                          field={field}
                          onUpdate={(updates) => onUpdate(field.id, updates)}
                          readonly={readonly}
                        />
                      </CardContent>
                    </CollapsibleContent>
                  </Collapsible>
                </Card>
              ))}
            </div>
          </ScrollArea>
        )}
      </div>

      {/* 底部统计信息 */}
      {filteredFields.length > 0 && (
        <Card>
          <CardContent className="py-3">
            <div className="text-sm text-gray-500 text-center">
              显示 {filteredFields.length} / {fieldConfigs.length} 个字段
              {searchTerm && ` · 搜索: "${searchTerm}"`}
              {filterType !== 'all' && ` · 过滤: ${filterType}`}
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  )
}