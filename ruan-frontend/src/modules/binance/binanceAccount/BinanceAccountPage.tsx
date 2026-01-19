'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { BinanceAccountListPanel } from './BinanceAccountListPanel'
import { BinanceAccountForm } from './BinanceAccountForm'
import { useCreateBinanceAccount, useUpdateBinanceAccount, useDeleteBinanceAccount} from './binanceAccount.hooks'
import { binanceAccountApi } from './binanceAccount.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { BinanceAccount, BinanceAccountCreateDto, BinanceAccountUpdateDto } from './binanceAccount.types'

export function BinanceAccountPage() {
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<BinanceAccount | null>(null)

  // CRUD 操作
  const createMutation = useCreateBinanceAccount()
  const updateMutation = useUpdateBinanceAccount()
  const deleteMutation = useDeleteBinanceAccount()

  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (item: BinanceAccount) => {
    setEditingItem(item)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: BinanceAccountCreateDto | BinanceAccountUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as BinanceAccountUpdateDto)
      } else {
        await createMutation.mutateAsync(data as BinanceAccountCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<BinanceAccount>()

  // 处理删除
  const handleDelete = async (item: BinanceAccount) => {
    deleteDialog.openDialog(item)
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
    console.log('刷新Binance账户表数据')
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await binanceAccountApi.export({})
      const filename = generateTimestampFilename('Binance账户表数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入Binance账户表数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Binance账户表管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog()}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        {/* 非树形结构：只显示列表面板 */}
        <BinanceAccountListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑Binance账户表' : '新增Binance账户表'}
            </DialogTitle>
          </DialogHeader>
          
          <BinanceAccountForm
            initialData={editingItem || undefined}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
          />
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: BinanceAccount) => item?.accountName || `ID: ${item?.id}`}
      />
    </div>
  )
}