'use client'

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'

/**
 * 通用删除确认对话框组件
 * 
 * 封装删除确认的常用逻辑：
 * - 单个删除确认
 * - 批量删除确认
 * - 自定义删除消息
 * - 加载状态处理
 */

export interface DeleteTarget<T = any> {
  type: 'single' | 'batch'
  record?: T
  records?: T[]
  ids?: number[]
  count?: number
}

interface DeleteConfirmDialogProps<T> {
  open: boolean
  onOpenChange: (open: boolean) => void
  target: DeleteTarget<T> | null
  onConfirm: () => void
  loading?: boolean
  
  // 自定义消息生成函数
  getRecordName?: (record: T) => string
  getSingleMessage?: (record: T, recordName: string) => string
  getBatchMessage?: (count: number) => string
  
  // 自定义文本
  title?: string
  confirmText?: string
  cancelText?: string
  
  // 样式配置
  confirmButtonClass?: string
}

export function DeleteConfirmDialog<T>({
  open,
  onOpenChange,
  target,
  onConfirm,
  loading = false,
  getRecordName = (record: any) => record.name || record.title || record.id?.toString() || '该项',
  getSingleMessage,
  getBatchMessage,
  title = '确认删除',
  confirmText = '确认删除',
  cancelText = '取消',
  confirmButtonClass = 'bg-red-600 hover:bg-red-700',
}: DeleteConfirmDialogProps<T>) {
  
  // 生成删除消息
  const getMessage = () => {
    if (!target) return ''
    
    if (target.type === 'single' && target.record) {
      const recordName = getRecordName(target.record)
      if (getSingleMessage) {
        return getSingleMessage(target.record, recordName)
      }
      return `确定要删除 "${recordName}" 吗？此操作不可撤销。`
    }
    
    if (target.type === 'batch') {
      const count = target.count || target.ids?.length || target.records?.length || 0
      if (getBatchMessage) {
        return getBatchMessage(count)
      }
      return `确定要删除选中的 ${count} 项吗？此操作不可撤销。`
    }
    
    return '确定要删除吗？此操作不可撤销。'
  }

  const handleCancel = () => {
    if (!loading) {
      onOpenChange(false)
    }
  }

  const handleConfirm = () => {
    if (!loading) {
      onConfirm()
    }
  }

  return (
    <AlertDialog open={open} onOpenChange={onOpenChange}>
      <AlertDialogContent className="mx-4 sm:mx-0">
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>
            {getMessage()}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel onClick={handleCancel} disabled={loading}>
            {cancelText}
          </AlertDialogCancel>
          <AlertDialogAction
            onClick={handleConfirm}
            disabled={loading}
            className={confirmButtonClass}
          >
            {loading ? '删除中...' : confirmText}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}

/**
 * 预定义的常用删除消息生成器
 */
export const deleteMessageGenerators = {
  // 账户删除
  account: {
    getSingleMessage: (account: any, name: string) => 
      `确定要删除账户 "${name}" 吗？删除后该账户将无法登录系统。`,
    getBatchMessage: (count: number) => 
      `确定要删除选中的 ${count} 个账户吗？删除后这些账户将无法登录系统。`,
  },
  
  // 用户删除
  user: {
    getSingleMessage: (user: any, name: string) => 
      `确定要删除用户 "${name}" 吗？用户的所有数据将被永久删除。`,
    getBatchMessage: (count: number) => 
      `确定要删除选中的 ${count} 个用户吗？所有用户数据将被永久删除。`,
  },
  
  // 文件删除
  file: {
    getSingleMessage: (file: any, name: string) => 
      `确定要删除文件 "${name}" 吗？文件删除后无法恢复。`,
    getBatchMessage: (count: number) => 
      `确定要删除选中的 ${count} 个文件吗？文件删除后无法恢复。`,
  },
  
  // 订单删除
  order: {
    getSingleMessage: (order: any, name: string) => 
      `确定要删除订单 "${name}" 吗？订单相关的所有记录将被删除。`,
    getBatchMessage: (count: number) => 
      `确定要删除选中的 ${count} 个订单吗？所有相关记录将被删除。`,
  },
  
  // 通用删除（默认）
  default: {
    getSingleMessage: (record: any, name: string) => 
      `确定要删除 "${name}" 吗？此操作不可撤销。`,
    getBatchMessage: (count: number) => 
      `确定要删除选中的 ${count} 项吗？此操作不可撤销。`,
  },
}

/**
 * 快速创建特定类型的删除对话框
 */
export function createDeleteDialog<T>(
  type: keyof typeof deleteMessageGenerators,
  customConfig?: Partial<DeleteConfirmDialogProps<T>>
) {
  const messageGenerator = deleteMessageGenerators[type] || deleteMessageGenerators.default
  
  return function DeleteDialog(props: Omit<DeleteConfirmDialogProps<T>, 'getSingleMessage' | 'getBatchMessage'>) {
    return (
      <DeleteConfirmDialog
        {...props}
        getSingleMessage={messageGenerator.getSingleMessage}
        getBatchMessage={messageGenerator.getBatchMessage}
        {...customConfig}
      />
    )
  }
}

/**
 * 使用示例：
 * 
 * // 基础用法
 * <DeleteConfirmDialog
 *   open={deleteDialogOpen}
 *   onOpenChange={setDeleteDialogOpen}
 *   target={deleteTarget}
 *   onConfirm={handleDelete}
 *   loading={deleting}
 *   getRecordName={(account) => account.loginName}
 * />
 * 
 * // 使用预定义类型
 * const AccountDeleteDialog = createDeleteDialog('account')
 * <AccountDeleteDialog
 *   open={deleteDialogOpen}
 *   onOpenChange={setDeleteDialogOpen}
 *   target={deleteTarget}
 *   onConfirm={handleDelete}
 * />
 * 
 * // 自定义消息
 * <DeleteConfirmDialog
 *   open={deleteDialogOpen}
 *   onOpenChange={setDeleteDialogOpen}
 *   target={deleteTarget}
 *   onConfirm={handleDelete}
 *   getSingleMessage={(product, name) => `删除商品 "${name}" 将同时删除所有相关订单，确定继续吗？`}
 *   getBatchMessage={(count) => `批量删除 ${count} 个商品将影响相关订单，确定继续吗？`}
 * />
 */