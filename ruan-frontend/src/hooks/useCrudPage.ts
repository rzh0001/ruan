import { useState, useCallback } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { downloadExcel, generateTimestampFilename } from '@/utils/import-export'

/**
 * 通用 CRUD 页面逻辑 Hook
 * 统一管理表单对话框状态、编辑目标、删除确认、刷新、导入、导出等重复逻辑
 */

export interface CrudMutation<TInput> {
  mutateAsync: (data: TInput) => Promise<unknown>
  isPending: boolean
}

export interface CrudMutations<TCreate, TUpdate> {
  create: CrudMutation<TCreate>
  update: CrudMutation<TUpdate>
  del: CrudMutation<string>
}

export interface UseCrudPageOptions<TCreate> {
  /** 实体名称，用于错误日志 */
  entityName?: string
  /** 创建前的数据转换（如注入 parentId） */
  beforeCreate?: (data: TCreate) => TCreate | Promise<TCreate>
  /**
   * 刷新时 invalidate 的 query key
   * - 简单页面传 string，如 'account'
   * - 树形页面传 string[][]，如 [['sysDept'], ['sysDept', 'tree']]
   */
  queryKey?: string | string[][]
  /** 自定义导入处理（默认显示"开发中"提示） */
  onImport?: () => void | Promise<void>
  /** 导出 API 函数，提供后 handleExport 有效 */
  exportApi?: () => Promise<{ data: BlobPart }>
}

export function useCrudPage<T extends { id: string }, TCreate, TUpdate>(
  mutations: CrudMutations<TCreate, TUpdate>,
  options?: UseCrudPageOptions<TCreate>
) {
  const queryClient = useQueryClient()

  // 解构 options 的稳定字段：依赖数组使用这些字段而非整个 options 对象，
  // 避免调用方传入 inline object 时回调每次渲染都重建
  const {
    entityName,
    beforeCreate,
    queryKey,
    onImport,
    exportApi,
  }: UseCrudPageOptions<TCreate> = options ?? {}

  // 表单对话框状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<T | null>(null)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<T>()

  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (item: T) => {
    setEditingItem(item)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: TCreate | TUpdate) => {
    try {
      if (editingItem) {
        await mutations.update.mutateAsync(data as TUpdate)
      } else {
        const createData = beforeCreate
          ? await beforeCreate(data as TCreate)
          : (data as TCreate)
        await mutations.create.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      console.error(`创建/更新${entityName ?? ''}失败:`, error)
    }
  }

  // 处理删除
  const handleDelete = (item: T) => {
    deleteDialog.openDialog(item)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await mutations.del.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        console.error(`删除${entityName ?? ''}失败:`, error)
      }
    }
  }

  const isSubmitting = mutations.create.isPending || mutations.update.isPending

  // 刷新数据
  const handleRefresh = useCallback(() => {
    if (!queryKey) return
    const keys = typeof queryKey === 'string' ? [[queryKey]] : queryKey
    keys.forEach(k => queryClient.invalidateQueries({ queryKey: k }))
  }, [queryKey, queryClient])

  // 导入（默认占位）
  const handleImport = useCallback(async () => {
    if (onImport) {
      await onImport()
    } else {
      toast.info('导入功能开发中...')
    }
  }, [onImport])

  // 导出
  const handleExport = useCallback(async () => {
    if (!exportApi) return
    try {
      const response = await exportApi()
      const filename = generateTimestampFilename(`${entityName ?? ''}数据`, 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      const message = error instanceof Error ? error.message : '未知错误'
      toast.error(`导出失败: ${message}`)
    }
  }, [exportApi, entityName])

  return {
    isFormOpen,
    setIsFormOpen,
    editingItem,
    setEditingItem,
    deleteDialog,
    openCreateDialog,
    openEditDialog,
    handleFormSubmit,
    handleDelete,
    confirmDelete,
    isSubmitting,
    handleRefresh,
    handleImport,
    handleExport,
  }
}
