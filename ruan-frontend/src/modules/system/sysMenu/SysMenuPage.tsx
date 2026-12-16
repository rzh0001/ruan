'use client'

import {useState, useRef} from 'react'
import dynamic from 'next/dynamic'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
import {DeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ActionButtons} from '@/components/ActionButtons'
import {SysMenuTreeTable, type ExpandSignal} from './SysMenuTreeTable'
import {Input} from '@/components/ui/input'
import {Button} from '@/components/ui/button'
import {Search, RotateCcw, UnfoldVertical, FoldVertical} from 'lucide-react'
import {useCreateSysMenu, useUpdateSysMenu, useDeleteSysMenu, useSysMenuTree, sysMenuApi} from './sysMenu.data'
import {useCrudPage} from '@/hooks/useCrudPage'
import type {SysMenu, SysMenuCreateDto, SysMenuUpdateDto} from './sysMenu.data'
const SysMenuForm = dynamic(() => import('@/modules/system/sysMenu/SysMenuTreeTable').then(m => m.SysMenuForm), { ssr: false })

export function SysMenuPage() {
  // 树形结构的父节点ID
  const [parentId, setParentId] = useState<string | undefined>(undefined)
  // 树形视图搜索关键词（客户端过滤）
  const [keyword, setKeyword] = useState('')
  // 树形视图展开/折叠控制信号
  const [expandSignal, setExpandSignal] = useState<ExpandSignal>({ action: 'expand-all', seq: 0 })
  // 单调序号：保证同一毫秒内连续点击也产生不同信号，避免用时间戳去重时丢事件
  const expandSeqRef = useRef(0)

  // CRUD 操作
  const createMutation = useCreateSysMenu()
  const updateMutation = useUpdateSysMenu()
  const deleteMutation = useDeleteSysMenu()

  // 获取树形数据（用于传递给表单组件，避免重复请求）
  const { data: treeData } = useSysMenuTree()

  // 统一 CRUD 页面逻辑
  const crud = useCrudPage<SysMenu, SysMenuCreateDto, SysMenuUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '菜单',
      beforeCreate: (data) => ({
        ...data,
        parentId: data.parentId ?? null,
      } as SysMenuCreateDto),
      queryKey: [['sysMenu'], ['sysMenu', 'tree']],
      exportApi: () => sysMenuApi.export({}),
    }
  )

  // 打开创建对话框（支持传入父节点ID）
  const openCreateDialog = (parentNodeId?: string) => {
    setParentId(parentNodeId)
    crud.openCreateDialog()
  }

  // 打开编辑对话框
  const openEditDialog = (item: SysMenu) => {
    setParentId(undefined)
    crud.openEditDialog(item)
  }

  // 触发树形视图全部展开/折叠
  const triggerExpand = (action: 'expand-all' | 'collapse-all') => {
    expandSeqRef.current += 1
    setExpandSignal({ action, seq: expandSeqRef.current })
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">菜单管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog()}
          onRefresh={crud.handleRefresh}
          onExport={crud.handleExport}
          onImport={crud.handleImport}
          showImport={true}
          showExport={true}
          addPermission="system:menu:create"
          exportPermission="system:menu:export"
        />
      </div>

      {/* 工具栏：搜索 + 展开/折叠 + 刷新 */}
      <div className="flex items-center gap-2 px-4 py-2 border-b border-border shrink-0">
        {/* 搜索框 */}
        <div className="relative">
          <Search className="absolute left-2.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground pointer-events-none" />
          <Input
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="搜索菜单名称/编码..."
            allowClear
            className="h-8 w-64 pl-8"
          />
        </div>

        {/* 展开/折叠 */}
        <Button variant="ghost" size="sm" className="h-8" onClick={() => triggerExpand('expand-all')}>
          <UnfoldVertical className="h-4 w-4 mr-1" />
          展开
        </Button>
        <Button variant="ghost" size="sm" className="h-8" onClick={() => triggerExpand('collapse-all')}>
          <FoldVertical className="h-4 w-4 mr-1" />
          折叠
        </Button>

        {/* 刷新 */}
        <Button variant="ghost" size="sm" className="h-8" onClick={crud.handleRefresh}>
          <RotateCcw className="h-4 w-4 mr-1" />
          刷新
        </Button>
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0 py-2 px-4">
        <SysMenuTreeTable
          keyword={keyword}
          expandSignal={expandSignal}
          onEdit={openEditDialog}
          onDelete={crud.handleDelete}
          onAddChild={(parent) => openCreateDialog(parent.id)}
        />
      </div>

      {/* 表单对话框 */}
      <Dialog open={crud.isFormOpen} onOpenChange={crud.setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {crud.editingItem ? '编辑菜单' : '新增菜单'}
            </DialogTitle>
          </DialogHeader>
          
          <SysMenuForm
            initialData={crud.editingItem || undefined}
            parentId={parentId}
            treeData={treeData}
            onSubmit={crud.handleFormSubmit}
            onCancel={() => crud.setIsFormOpen(false)}
            loading={crud.isSubmitting}
          />
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={crud.deleteDialog.open}
        onOpenChange={crud.deleteDialog.setOpen}
        target={crud.deleteDialog.target}
        onConfirm={crud.confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysMenu) => item?.menuName || `ID: ${item?.id}`}
      />
    </div>
  )
}
