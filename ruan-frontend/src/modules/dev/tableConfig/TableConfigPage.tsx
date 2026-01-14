'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { TableConfigListPanel } from '@/modules/dev/tableConfig/TableConfigListPanel'
import { TableSelectorDialog } from './TableSelectorDialog'
import { useDeleteTableConfig, useGenerateDefaultConfig } from './tableConfig.hooks'
import { tableConfigApi } from './tableConfig.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { toast } from 'sonner'
import type { DevTableConfig } from './tableConfig.types'

export function TableConfigPage() {
  const router = useRouter()
  const { addTab } = useTabsStore()
  
  // 表单状态（仅用于删除确认）
  const [selectorDialogOpen, setSelectorDialogOpen] = useState(false)

  // CRUD 操作
  const deleteMutation = useDeleteTableConfig()
  const generateDefaultMutation = useGenerateDefaultConfig()

  // 打开表选择器对话框
  const openCreateDialog = () => {
    setSelectorDialogOpen(true)
  }

  // 处理表选择 - 自动生成默认配置并跳转到编辑页面
  const handleTableSelect = async (tableName: string) => {
    console.log('TableConfigPage - 收到表选择:', tableName)
    
    // 关闭选择器对话框
    setSelectorDialogOpen(false)
    
    try {
      // 调用后端API生成默认配置
      const result = await generateDefaultMutation.mutateAsync(tableName)
      const newConfig = result.data
      
      // 打开编辑页面的新tab
      const tabHref = `/dev/tableConfig/edit/${newConfig.id}`
      console.log('TableConfigPage - 准备添加编辑tab:', tabHref)
      
      addTab({
        title: `编辑 - ${newConfig.tableName}`,
        href: tabHref,
        closable: true,
      })
      
      console.log('TableConfigPage - 准备导航到编辑页面:', tabHref)
      
      // 导航到编辑页面
      router.push(tabHref)
      
    } catch (error) {
      console.error('生成默认配置失败:', error)
      // 错误已在hook中处理，这里不需要额外处理
    }
  }

  // 打开编辑页面（新tab）
  const openEditDialog = (tableConfig: DevTableConfig) => {
    // 打开新tab进行编辑
    const tabHref = `/dev/tableConfig/edit/${tableConfig.id}`
    
    addTab({
      title: `编辑 - ${tableConfig.tableName}`,
      href: tabHref,
      closable: true,
    })
    
    // 导航到编辑页面
    router.push(tabHref)
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<DevTableConfig>()

  // 处理删除
  const handleDelete = async (tableConfig: DevTableConfig) => {
    deleteDialog.openDialog(tableConfig)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    // TODO: 刷新列表数据
    console.log('刷新开发工具表配置数据')
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await tableConfigApi.export({})
      const filename = generateTimestampFilename('开发工具表配置数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入开发工具表配置数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">开发工具表配置管理</h1>
        </div>
        
        <ActionButtons
          onAdd={openCreateDialog}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        {/* CRUD模式：只显示列表面板 */}
        <TableConfigListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
      </div>

      {/* 表选择器对话框 */}
      <TableSelectorDialog
        open={selectorDialogOpen}
        onOpenChange={setSelectorDialogOpen}
        onTableSelect={handleTableSelect}
        loading={generateDefaultMutation.isPending}
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevTableConfig) => item?.tableName || `ID: ${item?.id}`}
      />
    </div>
  )
}