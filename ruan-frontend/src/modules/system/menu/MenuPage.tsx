'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { MenuTreePanel } from '@/modules/system/menu/MenuTreePanel'
import { MenuListPanel } from '@/modules/system/menu/MenuListPanel'
import { MenuForm } from './MenuForm'
import { useCreateMenu, useUpdateMenu, useDeleteMenu, useMenuTree } from './menu.hooks'
import { menuApi } from './menu.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { SysMenu, MenuCreateDto, MenuUpdateDto } from './menu.types'

export function MenuPage() {
  // 选中的菜单（用于右侧列表过滤）
  const [selectedMenuId, setSelectedMenuId] = useState<number | null>(null)
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysMenu | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateMenu()
  const updateMutation = useUpdateMenu()
  const deleteMutation = useDeleteMenu()
  const { refetch: refetchTree } = useMenuTree()

  // 处理树形节点选择
  const handleTreeNodeSelect = (menuId: number | null) => {
    setSelectedMenuId(menuId)
  }

  // 打开创建对话框
  const openCreateDialog = (parentMenuId?: number) => {
    setParentId(parentMenuId)
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (menu: SysMenu) => {
    setEditingItem(menu)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: MenuCreateDto | MenuUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as MenuUpdateDto)
      } else {
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        const createData = { 
          ...data, 
          parentId: data.parentId !== undefined ? data.parentId : (parentId || 0) 
        } as MenuCreateDto
        console.log('🚀 Creating menu with data:', createData)
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      setParentId(undefined)
      // 刷新树数据
      refetchTree()
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deletingMenu, setDeletingMenu] = useState<SysMenu | null>(null)

  // 处理删除
  const handleDelete = async (menu: SysMenu) => {
    setDeletingMenu(menu)
    setDeleteDialogOpen(true)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deletingMenu) {
      try {
        await deleteMutation.mutateAsync(deletingMenu.id)
        setDeleteDialogOpen(false)
        setDeletingMenu(null)
        // 刷新树数据
        refetchTree()
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    refetchTree()
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await menuApi.export({})
      const filename = generateTimestampFilename('菜单数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入菜单数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">菜单管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog(0)}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        <div className="h-full flex gap-6">
          {/* 左侧菜单结构 */}
          <div className="w-80 flex-shrink-0">
            <div className="h-full border border-gray-200 rounded-lg bg-white flex flex-col">
              <div className="p-4 border-b border-gray-200 flex-shrink-0">
                <h2 className="text-base font-semibold text-gray-900">菜单结构</h2>
              </div>
              <div className="flex-1 min-h-0 overflow-hidden">
                <MenuTreePanel
                  selectedMenuId={selectedMenuId}
                  onNodeSelect={handleTreeNodeSelect}
                  onAdd={openCreateDialog}
                  onEdit={openEditDialog}
                  onDelete={handleDelete}
                />
              </div>
            </div>
          </div>

          {/* 右侧菜单列表 */}
          <div className="flex-1 min-h-0">
            <MenuListPanel
              selectedMenuId={selectedMenuId}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedMenuId(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑菜单' : '新增菜单'}
            </DialogTitle>
          </DialogHeader>
          
          <MenuForm
            initialData={editingItem || undefined}
            defaultParentId={parentId} // 传递预设的父菜单ID
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
          />
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <AlertDialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认删除</AlertDialogTitle>
            <AlertDialogDescription>
              确定要删除菜单"{deletingMenu?.menuName}"吗？此操作无法撤销。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>取消</AlertDialogCancel>
            <AlertDialogAction 
              onClick={confirmDelete}
              className="bg-red-600 hover:bg-red-700"
            >
              确定删除
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}