'use client'

/**
 * 通用状态标签组件
 * 
 * 用于显示各种状态，避免重复的状态渲染逻辑
 */

interface StatusBadgeProps {
  status: number | string
  options: {
    value: number | string
    label: string
    variant: 'success' | 'danger' | 'warning' | 'info' | 'default'
  }[]
  defaultLabel?: string
}

const variantStyles = {
  success: 'bg-chart-3/10 text-green-600',
  danger: 'bg-destructive/10 text-destructive',
  warning: 'bg-yellow-500/10 text-yellow-600',
  info: 'bg-primary/10 text-primary',
  default: 'bg-muted text-muted-foreground',
}

export function StatusBadge({ status, options, defaultLabel = '未知' }: StatusBadgeProps) {
  const option = options.find(opt => opt.value === status)
  const label = option?.label || defaultLabel
  const variant = option?.variant || 'default'
  
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 text-xs font-medium ${variantStyles[variant]}`}>
      {label}
    </span>
  )
}

/**
 * 预定义的常用状态配置
 */
export const commonStatusOptions = {
  // 启用/禁用状态
  enableDisable: [
    { value: 1, label: '启用', variant: 'success' as const },
    { value: 0, label: '禁用', variant: 'danger' as const },
  ],
  
  // 账户类型
  accountType: [
    { value: 1, label: '管理员', variant: 'info' as const },
    { value: 2, label: '普通用户', variant: 'default' as const },
  ],
  
  // 审核状态
  auditStatus: [
    { value: 0, label: '待审核', variant: 'warning' as const },
    { value: 1, label: '已通过', variant: 'success' as const },
    { value: 2, label: '已拒绝', variant: 'danger' as const },
  ],
  
  // 订单状态
  orderStatus: [
    { value: 'pending', label: '待付款', variant: 'warning' as const },
    { value: 'paid', label: '已付款', variant: 'info' as const },
    { value: 'shipped', label: '已发货', variant: 'info' as const },
    { value: 'completed', label: '已完成', variant: 'success' as const },
    { value: 'cancelled', label: '已取消', variant: 'danger' as const },
  ],
}