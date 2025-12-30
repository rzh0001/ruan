'use client'

import React from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import { Separator } from '@/components/ui/separator'
import { Settings, Database } from 'lucide-react'
import type { TableStructure } from './tableConfig.types'

interface FormData {
  tableName: string
  tableComment: string
  moduleName: string
  packageName: string
  className: string
  functionName: string
  isTree: boolean
  treeNodeField: string
  treeNameField: string
  treeCodeField: string
}

interface BasicConfigPanelProps {
  /** 表单数据 */
  formData: FormData
  /** 更新回调 */
  onChange: (formData: FormData) => void
  /** 选中的表结构信息 */
  selectedTable?: TableStructure | null
}

/**
 * 基础配置面板组件
 * 提供表的基础信息配置和生成选项配置
 */
export function BasicConfigPanel({
  formData,
  onChange,
  selectedTable
}: BasicConfigPanelProps) {
  
  const handleInputChange = (field: keyof FormData, value: string | boolean) => {
    onChange({
      ...formData,
      [field]: value
    })
  }

  return (
    <div className="space-y-6">
      {/* 基础信息 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center">
            <Database className="mr-2 h-5 w-5" />
            基础信息
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="space-y-2">
              <Label htmlFor="tableName">表名 *</Label>
              <Input
                id="tableName"
                value={formData.tableName}
                disabled
                className="bg-gray-50"
              />
              <p className="text-xs text-gray-500">数据库表名，不可修改</p>
            </div>
            
            <div className="space-y-2">
              <Label htmlFor="tableComment">表注释</Label>
              <Input
                id="tableComment"
                value={formData.tableComment}
                onChange={(e) => handleInputChange('tableComment', e.target.value)}
                placeholder="请输入表注释"
              />
              <p className="text-xs text-gray-500">表的业务描述</p>
            </div>
            
            <div className="space-y-2">
              <Label htmlFor="moduleName">模块名称 *</Label>
              <Input
                id="moduleName"
                value={formData.moduleName}
                onChange={(e) => handleInputChange('moduleName', e.target.value)}
                placeholder="如：system、dev、job等"
                required
              />
              <p className="text-xs text-gray-500">模块名称，用于包路径</p>
            </div>
            
            <div className="space-y-2">
              <Label htmlFor="packageName">包名 *</Label>
              <Input
                id="packageName"
                value={formData.packageName}
                onChange={(e) => handleInputChange('packageName', e.target.value)}
                placeholder="com.ruanzh"
                required
              />
              <p className="text-xs text-gray-500">Java包名前缀</p>
            </div>
            
            <div className="space-y-2">
              <Label htmlFor="className">类名 *</Label>
              <Input
                id="className"
                value={formData.className}
                onChange={(e) => handleInputChange('className', e.target.value)}
                placeholder="SysAccount"
                required
              />
              <p className="text-xs text-gray-500">Java类名，PascalCase格式</p>
            </div>
            
            <div className="space-y-2">
              <Label htmlFor="functionName">功能名称 *</Label>
              <Input
                id="functionName"
                value={formData.functionName}
                onChange={(e) => handleInputChange('functionName', e.target.value)}
                placeholder="账户管理"
                required
              />
              <p className="text-xs text-gray-500">业务功能描述</p>
            </div>
          </div>

          {/* 表结构信息展示 */}
          {selectedTable && (
            <div className="mt-6 p-4 bg-gray-50 rounded-lg">
              <h4 className="font-medium mb-2">表结构信息</h4>
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4 text-sm">
                <div>
                  <span className="text-gray-500">数据库：</span>
                  <span className="font-medium">{selectedTable.schemaName}</span>
                </div>
                <div>
                  <span className="text-gray-500">表类型：</span>
                  <span className="font-medium">{selectedTable.tableType}</span>
                </div>
                <div>
                  <span className="text-gray-500">字段数量：</span>
                  <span className="font-medium">{selectedTable.columns.length}</span>
                </div>
                <div>
                  <span className="text-gray-500">主键字段：</span>
                  <span className="font-medium">
                    {selectedTable.columns.find(c => c.isPrimaryKey)?.columnName || '无'}
                  </span>
                </div>
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      {/* 树形结构配置 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center">
            <Settings className="mr-2 h-5 w-5" />
            树形结构配置
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <Label htmlFor="isTree" className="text-sm font-medium">
                启用树形结构
              </Label>
              <p className="text-xs text-gray-500 mt-1">
                启用后将生成支持树形结构的代码
              </p>
            </div>
            <Switch
              id="isTree"
              checked={formData.isTree}
              onCheckedChange={(checked) => handleInputChange('isTree', checked)}
            />
          </div>

          {formData.isTree && (
            <>
              <Separator />
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div className="space-y-2">
                  <Label htmlFor="treeNodeField">父节点字段</Label>
                  <Input
                    id="treeNodeField"
                    value={formData.treeNodeField}
                    onChange={(e) => handleInputChange('treeNodeField', e.target.value)}
                    placeholder="parent_id"
                  />
                  <p className="text-xs text-gray-500">父节点ID字段名</p>
                </div>
                
                <div className="space-y-2">
                  <Label htmlFor="treeNameField">节点名称字段</Label>
                  <Input
                    id="treeNameField"
                    value={formData.treeNameField}
                    onChange={(e) => handleInputChange('treeNameField', e.target.value)}
                    placeholder="name"
                  />
                  <p className="text-xs text-gray-500">节点显示名称字段</p>
                </div>
                
                <div className="space-y-2">
                  <Label htmlFor="treeCodeField">节点编码字段</Label>
                  <Input
                    id="treeCodeField"
                    value={formData.treeCodeField}
                    onChange={(e) => handleInputChange('treeCodeField', e.target.value)}
                    placeholder="code"
                  />
                  <p className="text-xs text-gray-500">节点编码字段（可选）</p>
                </div>
              </div>
            </>
          )}
        </CardContent>
      </Card>
    </div>
  )
}