'use client'

import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { toast } from 'sonner'

/**
 * 通用 CRUD 操作 Hook
 * 
 * 只抽象操作逻辑，不涉及 UI：
 * - 弹窗状态管理
 * - CRUD 操作封装
 * - 成功/失败处理
 */
export function useCrudActions<T, TCreate, TUpdate>(
  api: {
    create: (data: TCreate) => Promise<any>
    update: (data: TUpdate) => Promise<any>
    delete: (id: number) => Promise<any>
    batchDelete: (ids: number[]) => Promise<any>
  },
  onSuccess?: () => void
) {
  // 弹窗状态
  const [dialogOpen, setDialogOpen] = useState(false)
  const [dialogMode, setDialogMode] = useState<'create' | 'edit' | 'detail'>('create')
  const [currentRecord, setCurrentRecord] = useState<T | null>(null)
  
  // 删除确认状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{
    type: 'single' | 'batch'
    record?: T
    records?: T[]
    ids?: number[]
    count?: number
  } | null>(null)

  // CRUD 操作
  const createMutation = useMutation({
    mutationFn: api.create,
    onSuccess: () => {
      toast.success('创建成功')
      setDialogOpen(false)
      onSuccess?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建失败')
    },
  })

  const updateMutation = useMutation({
    mutationFn: api.update,
    onSuccess: () => {
      toast.success('更新成功')
      setDialogOpen(false)
      onSuccess?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新失败')
    },
  })

  const deleteMutation = useMutation({
    mutationFn: api.delete,
    onSuccess: () => {
      toast.success('删除成功')
      setDeleteDialogOpen(false)
      setDeleteTarget(null)
      onSuccess?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除失败')
    },
  })

  const batchDeleteMutation = useMutation({
    mutationFn: api.batchDelete,
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 项`)
      setDeleteDialogOpen(false)
      setDeleteTarget(null)
      onSuccess?.()
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })

  // 操作方法
  const openCreateDialog = () => {
    setDialogMode('create')
    setCurrentRecord(null)
    setDialogOpen(true)
  }

  const openEditDialog = (record: T) => {
    setDialogMode('edit')
    setCurrentRecord(record)
    setDialogOpen(true)
  }

  const openDetailDialog = (record: T) => {
    setDialogMode('detail')
    setCurrentRecord(record)
    setDialogOpen(true)
  }

  const closeDialog = () => {
    setDialogOpen(false)
    setCurrentRecord(null)
  }

  const confirmDelete = (record: T) => {
    setDeleteTarget({ type: 'single', record })
    setDeleteDialogOpen(true)
  }

  const confirmBatchDelete = (ids: number[]) => {
    setDeleteTarget({ type: 'batch', ids, count: ids.length })
    setDeleteDialogOpen(true)
  }

  const executeDelete = () => {
    if (deleteTarget?.type === 'single' && deleteTarget.record) {
      deleteMutation.mutate((deleteTarget.record as any).id)
    } else if (deleteTarget?.type === 'batch' && deleteTarget.ids) {
      batchDeleteMutation.mutate(deleteTarget.ids)
    }
  }

  const cancelDelete = () => {
    setDeleteDialogOpen(false)
    setDeleteTarget(null)
  }

  return {
    // 弹窗状态
    dialogOpen,
    dialogMode,
    currentRecord,
    deleteDialogOpen,
    deleteTarget,
    
    // 加载状态
    loading: createMutation.isPending || updateMutation.isPending || 
             deleteMutation.isPending || batchDeleteMutation.isPending,
    
    // 操作方法
    openCreateDialog,
    openEditDialog,
    openDetailDialog,
    closeDialog,
    confirmDelete,
    confirmBatchDelete,
    executeDelete,
    cancelDelete,
    
    // 提交方法
    create: createMutation.mutate,
    update: updateMutation.mutate,
  }
}