'use client'

import React from 'react'
import {
  AlertDialog,
  AlertDialogContent,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogCancel,
  AlertDialogAction,
} from '@/components/ui/alert-dialog'

/**
 * 删除确认对话框的通用接口
 */
export interface DeleteConfirmDialogProps<T = unknown> {
  /** 对话框是否打开 */
  open: boolean
  /** 对话框打开状态变化回调 */
  onOpenChange: (open: boolean) => void
  /** 要删除的目标对象 */
  target: T | null
  /** 确认删除回调 */
  onConfirm: () => void | Promise<void>
  /** 是否正在删除中 */
  loading?: boolean
  /** 获取记录名称的函数 */
  getRecordName?: (item: T) => string
  /** 自定义标题 */
  title?: string
  /** 自定义描述 */
  description?: string
  /** 自定义确认按钮文本 */
  confirmText?: string
  /** 自定义取消按钮文本 */
  cancelText?: string
}

/**
 * 通用删除确认对话框组件
 */
export function DeleteConfirmDialog<T = unknown>({
  open,
  onOpenChange,
  target,
  onConfirm,
  loading = false,
  getRecordName,
  title = '确认删除',
  description,
  confirmText = '确定删除',
  cancelText = '取消',
}: DeleteConfirmDialogProps<T>) {
  // 生成默认描述
  const getDefaultDescription = () => {
    if (description) {
      return description
    }
    
    const recordName = target && getRecordName ? getRecordName(target) : '此项'
    return `确定要删除"${recordName}"吗？此操作无法撤销。`
  }

  const handleConfirm = async () => {
    try {
      await onConfirm()
    } catch (error) {
      // 错误处理由调用方负责
      console.error('删除操作失败:', error)
    }
  }

  return (
    <AlertDialog open={open} onOpenChange={onOpenChange}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>
            {getDefaultDescription()}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel disabled={loading}>
            {cancelText}
          </AlertDialogCancel>
          <AlertDialogAction
            onClick={handleConfirm}
            disabled={loading}
            className="bg-red-600 hover:bg-red-700"
          >
            {loading ? '删除中...' : confirmText}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}

/**
 * 创建特定类型的删除确认对话框组件
 * 这是一个工厂函数，用于创建类型安全的删除对话框
 */
export function createDeleteDialog<T>(defaultConfig?: Partial<DeleteConfirmDialogProps<T>>) {
  return function TypedDeleteConfirmDialog(props: DeleteConfirmDialogProps<T>) {
    return <DeleteConfirmDialog<T> {...defaultConfig} {...props} />
  }
}

/**
 * 删除确认对话框的Hook
 * 提供状态管理和操作方法
 */
export function useDeleteConfirmDialog<T>() {
  const [open, setOpen] = React.useState(false)
  const [target, setTarget] = React.useState<T | null>(null)

  const openDialog = (item: T) => {
    setTarget(item)
    setOpen(true)
  }

  const closeDialog = () => {
    setOpen(false)
    setTarget(null)
  }

  const reset = () => {
    setTarget(null)
  }

  return {
    open,
    target,
    openDialog,
    closeDialog,
    reset,
    setOpen,
    setTarget,
  }
}

/**
 * 批量删除确认对话框组件
 */
export interface BatchDeleteConfirmDialogProps {
  /** 对话框是否打开 */
  open: boolean
  /** 对话框打开状态变化回调 */
  onOpenChange: (open: boolean) => void
  /** 选中的项目数量 */
  selectedCount: number
  /** 确认删除回调 */
  onConfirm: () => void | Promise<void>
  /** 是否正在删除中 */
  loading?: boolean
  /** 自定义标题 */
  title?: string
  /** 自定义确认按钮文本 */
  confirmText?: string
  /** 自定义取消按钮文本 */
  cancelText?: string
}

export function BatchDeleteConfirmDialog({
  open,
  onOpenChange,
  selectedCount,
  onConfirm,
  loading = false,
  title = '确认批量删除',
  confirmText = '确定删除',
  cancelText = '取消',
}: BatchDeleteConfirmDialogProps) {
  const handleConfirm = async () => {
    try {
      await onConfirm()
    } catch (error) {
      console.error('批量删除操作失败:', error)
    }
  }

  return (
    <AlertDialog open={open} onOpenChange={onOpenChange}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>
            确定要删除选中的 {selectedCount} 个项目吗？此操作无法撤销。
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel disabled={loading}>
            {cancelText}
          </AlertDialogCancel>
          <AlertDialogAction
            onClick={handleConfirm}
            disabled={loading}
            className="bg-red-600 hover:bg-red-700"
          >
            {loading ? '删除中...' : confirmText}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}