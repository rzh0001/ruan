'use client'

import { useState } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Switch } from '@/components/ui/switch'
import { Badge } from '@/components/ui/badge'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Settings, Edit } from 'lucide-react'
import { DataTable } from '@/modules/commons/components/DataTable'
import type { TableColumn } from '@/modules/commons/components/DataTable'

interface ColumnConfigPanelProps {
  columns: any[]
  onChange: (columns: any[]) => void
}

export function ColumnConfigPanel({ columns, onChange }: ColumnConfigPanelProps) {
  const [editingColumn, setEditingColumn] = useState<any | null>(null)
  const [editDialogOpen, setEditDialogOpen] = useState(false)

  const updateColumn = (index: number, field: string, value: any) => {
    const newColumns = [...columns]
    newColumns[index] = { ...newColumns[index], [field]: value }
    onChange(newColumns)
  }

  const handleEditColumn = (column: any) => {
    setEditingColumn(column)
    setEditDialogOpen(true)
  }

  const handleSaveColumn = (updatedColumn: any) => {
    const index = columns.findIndex(c => c.columnName === updatedColumn.columnName)
    if (index >= 0) {
      updateColumn(index, 'fieldLabel', updatedColumn.fieldLabel)
      updateColumn(index, 'javaFieldName', updatedColumn.javaFieldName)
      updateColumn(index, 'javaType', updatedColumn.javaType)
      updateColumn(index, 'formType', updatedColumn.formType)
      updateColumn(index, 'queryType', updatedColumn.queryType)
      updateColumn(index, 'isRequired', updatedColumn.isRequired)
      updateColumn(index, 'isReadonly', updatedColumn.isReadonly)
      updateColumn(index, 'isQueryField', updatedColumn.isQueryField)
      updateColumn(index, 'isListShow', updatedColumn.isListShow)
      updateColumn(index, 'isIgnored', updatedColumn.isIgnored)
      updateColumn(index, 'dictCode', updatedColumn.dictCode)
    }
    setEditDialogOpen(false)
    setEditingColumn(null)
  }

  const tableColumns: TableColumn[] = [
    { key: 'columnName', label: '字段名', visible: true, width: '150px' },
    { key: 'fieldLabel', label: '显示名称', visible: true, width: '120px' },
    { key: 'javaType', label: 'Java类型', visible: true, width: '100px' },
    { key: 'formType', label: '表单类型', visible: true, width: '100px' },
    { key: 'flags', label: '标记', visible: true, width: '200px' },
    { key: 'queryType', label: '查询类型', visible: true, width: '100px' },
  ]

  const renderCell = (item: any, columnKey: string) => {
    switch (columnKey) {
      case 'columnName':
        return (
          <div className="flex items-center gap-2">
            <code className="text-sm font-mono bg-gray-100 px-2 py-1 rounded">
              {item.columnName}
            </code>
            {item.isPrimaryKey && <Badge variant="default" className="text-xs">主键</Badge>}
          </div>
        )
      case 'fieldLabel':
        return (
          <Input
            value={item.fieldLabel || ''}
            onChange={(e) => {
              const index = columns.findIndex(c => c.columnName === item.columnName)
              updateColumn(index, 'fieldLabel', e.target.value)
            }}
            className="h-8 text-sm"
            placeholder="显示名称"
          />
        )
      case 'javaType':
        return <span className="text-sm text-blue-600">{item.javaType}</span>
      case 'formType':
        return (
          <Select
            value={item.formType}
            onValueChange={(value) => {
              const index = columns.findIndex(c => c.columnName === item.columnName)
              updateColumn(index, 'formType', value)
            }}
          >
            <SelectTrigger className="h-8 text-sm">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="input">文本框</SelectItem>
              <SelectItem value="textarea">多行文本</SelectItem>
              <SelectItem value="number">数字</SelectItem>
              <SelectItem value="select">下拉选择</SelectItem>
              <SelectItem value="switch">开关</SelectItem>
              <SelectItem value="date">日期</SelectItem>
              <SelectItem value="datetime">日期时间</SelectItem>
            </SelectContent>
          </Select>
        )
      case 'flags':
        return (
          <div className="flex flex-wrap gap-1">
            <div className="flex items-center space-x-1">
              <Switch
                checked={item.isRequired}
                onCheckedChange={(checked) => {
                  const index = columns.findIndex(c => c.columnName === item.columnName)
                  updateColumn(index, 'isRequired', checked)
                }}
                className="scale-75"
              />
              <span className="text-xs">必填</span>
            </div>
            <div className="flex items-center space-x-1">
              <Switch
                checked={item.isQueryField}
                onCheckedChange={(checked) => {
                  const index = columns.findIndex(c => c.columnName === item.columnName)
                  updateColumn(index, 'isQueryField', checked)
                }}
                className="scale-75"
              />
              <span className="text-xs">查询</span>
            </div>
            <div className="flex items-center space-x-1">
              <Switch
                checked={item.isListShow}
                onCheckedChange={(checked) => {
                  const index = columns.findIndex(c => c.columnName === item.columnName)
                  updateColumn(index, 'isListShow', checked)
                }}
                className="scale-75"
              />
              <span className="text-xs">列表</span>
            </div>
            <div className="flex items-center space-x-1">
              <Switch
                checked={item.isIgnored}
                onCheckedChange={(checked) => {
                  const index = columns.findIndex(c => c.columnName === item.columnName)
                  updateColumn(index, 'isIgnored', checked)
                }}
                className="scale-75"
              />
              <span className="text-xs">忽略</span>
            </div>
          </div>
        )
      case 'queryType':
        return item.isQueryField ? (
          <Select
            value={item.queryType}
            onValueChange={(value) => {
              const index = columns.findIndex(c => c.columnName === item.columnName)
              updateColumn(index, 'queryType', value)
            }}
          >
            <SelectTrigger className="h-8 text-sm">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="eq">等于</SelectItem>
              <SelectItem value="like">模糊</SelectItem>
              <SelectItem value="gt">大于</SelectItem>
              <SelectItem value="ge">大于等于</SelectItem>
              <SelectItem value="lt">小于</SelectItem>
              <SelectItem value="le">小于等于</SelectItem>
              <SelectItem value="between">范围</SelectItem>
            </SelectContent>
          </Select>
        ) : (
          <span className="text-gray-400 text-sm">-</span>
        )
      default:
        return null
    }
  }

  const renderActions = (item: any) => (
    <Button
      variant="ghost"
      size="sm"
      onClick={() => handleEditColumn(item)}
    >
      <Edit className="h-4 w-4" />
    </Button>
  )

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center">
          <Settings className="mr-2 h-5 w-5" />
          字段配置
        </CardTitle>
        <CardDescription>
          配置每个字段的显示和验证规则，可以直接在表格中修改基本设置，点击编辑按钮进行详细配置
        </CardDescription>
      </CardHeader>
      <CardContent>
        <DataTable
          columns={tableColumns}
          data={columns}
          getRowId={(item) => columns.indexOf(item)}
          renderCell={renderCell}
          renderActions={renderActions}
          showSelection={false}
          emptyText="没有字段配置"
        />

        {/* 详细编辑对话框 */}
        <Dialog open={editDialogOpen} onOpenChange={setEditDialogOpen}>
          <DialogContent className="max-w-2xl">
            <DialogHeader>
              <DialogTitle>编辑字段配置 - {editingColumn?.columnName}</DialogTitle>
              <DialogDescription>
                详细配置字段的各项属性
              </DialogDescription>
            </DialogHeader>
            
            {editingColumn && (
              <ColumnDetailForm
                column={editingColumn}
                onSave={handleSaveColumn}
                onCancel={() => setEditDialogOpen(false)}
              />
            )}
          </DialogContent>
        </Dialog>
      </CardContent>
    </Card>
  )
}

// 详细编辑表单组件
function ColumnDetailForm({ 
  column, 
  onSave, 
  onCancel 
}: { 
  column: any
  onSave: (column: any) => void
  onCancel: () => void
}) {
  const [formData, setFormData] = useState(column)

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    onSave(formData)
  }

  const updateField = (field: string, value: any) => {
    setFormData((prev: any) => ({ ...prev, [field]: value }))
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div className="grid grid-cols-2 gap-4">
        <div className="space-y-2">
          <Label>字段显示名称</Label>
          <Input
            value={formData.fieldLabel || ''}
            onChange={(e) => updateField('fieldLabel', e.target.value)}
          />
        </div>
        <div className="space-y-2">
          <Label>Java字段名</Label>
          <Input
            value={formData.javaFieldName || ''}
            onChange={(e) => updateField('javaFieldName', e.target.value)}
          />
        </div>
        <div className="space-y-2">
          <Label>Java类型</Label>
          <Input
            value={formData.javaType || ''}
            onChange={(e) => updateField('javaType', e.target.value)}
          />
        </div>
        <div className="space-y-2">
          <Label>数据字典编码</Label>
          <Input
            value={formData.dictCode || ''}
            onChange={(e) => updateField('dictCode', e.target.value)}
            placeholder="如：sys_status"
          />
        </div>
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div className="space-y-2">
          <Label>表单类型</Label>
          <Select
            value={formData.formType}
            onValueChange={(value) => updateField('formType', value)}
          >
            <SelectTrigger>
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="input">文本输入框</SelectItem>
              <SelectItem value="textarea">多行文本</SelectItem>
              <SelectItem value="number">数字输入框</SelectItem>
              <SelectItem value="select">下拉选择</SelectItem>
              <SelectItem value="radio">单选按钮</SelectItem>
              <SelectItem value="checkbox">复选框</SelectItem>
              <SelectItem value="switch">开关</SelectItem>
              <SelectItem value="date">日期选择</SelectItem>
              <SelectItem value="datetime">日期时间选择</SelectItem>
              <SelectItem value="time">时间选择</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div className="space-y-2">
          <Label>查询类型</Label>
          <Select
            value={formData.queryType}
            onValueChange={(value) => updateField('queryType', value)}
            disabled={!formData.isQueryField}
          >
            <SelectTrigger>
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="eq">等于</SelectItem>
              <SelectItem value="ne">不等于</SelectItem>
              <SelectItem value="like">模糊查询</SelectItem>
              <SelectItem value="gt">大于</SelectItem>
              <SelectItem value="ge">大于等于</SelectItem>
              <SelectItem value="lt">小于</SelectItem>
              <SelectItem value="le">小于等于</SelectItem>
              <SelectItem value="in">包含</SelectItem>
              <SelectItem value="between">范围查询</SelectItem>
            </SelectContent>
          </Select>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div className="flex items-center space-x-2">
          <Switch
            checked={formData.isRequired}
            onCheckedChange={(checked) => updateField('isRequired', checked)}
          />
          <Label>必填字段</Label>
        </div>
        <div className="flex items-center space-x-2">
          <Switch
            checked={formData.isReadonly}
            onCheckedChange={(checked) => updateField('isReadonly', checked)}
          />
          <Label>只读字段</Label>
        </div>
        <div className="flex items-center space-x-2">
          <Switch
            checked={formData.isQueryField}
            onCheckedChange={(checked) => updateField('isQueryField', checked)}
          />
          <Label>查询字段</Label>
        </div>
        <div className="flex items-center space-x-2">
          <Switch
            checked={formData.isListShow}
            onCheckedChange={(checked) => updateField('isListShow', checked)}
          />
          <Label>列表显示</Label>
        </div>
        <div className="flex items-center space-x-2">
          <Switch
            checked={formData.isIgnored}
            onCheckedChange={(checked) => updateField('isIgnored', checked)}
          />
          <Label>忽略字段</Label>
        </div>
      </div>

      <div className="flex justify-end space-x-2 pt-4">
        <Button type="button" variant="outline" onClick={onCancel}>
          取消
        </Button>
        <Button type="submit">
          保存
        </Button>
      </div>
    </form>
  )
}