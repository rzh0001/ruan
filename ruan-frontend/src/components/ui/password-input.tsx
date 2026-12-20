'use client'

import * as React from 'react'
import { Eye, EyeOff } from 'lucide-react'

import { Input } from '@/components/ui/input'
import { cn } from '@/lib/utils'

/**
 * 密码输入框：右侧带「显示/隐藏」眼睛按钮的 Input。
 *
 * 所有密码框统一用本组件（登录 / 强制改密 / 个人设置改密 / 新增账户 / 分享访问密码），
 * 保证交互和视觉一致：
 * - 默认密文（type=password），点击眼睛切换明文（type=text）
 * - 按钮为 type="button"，不会触发表单提交；带 aria-label/title 便于可访问与提示
 * - 按钮与左侧图标（如 LockKeyhole）互不遮挡：调用方 className 里的 pl-9 保留，
 *   组件内部给 Input 追加 pr-10 给按钮留出空间
 */
export interface PasswordInputProps extends Omit<React.ComponentProps<typeof Input>, 'type'> {
  /** 是否默认显示明文（默认 false = 密文） */
  defaultVisible?: boolean
}

export function PasswordInput({ className, defaultVisible = false, ...props }: PasswordInputProps) {
  const [visible, setVisible] = React.useState(defaultVisible)

  return (
    <div className="relative w-full">
      <Input
        type={visible ? 'text' : 'password'}
        className={cn('pr-10', className)}
        {...props}
      />
      <button
        type="button"
        tabIndex={0}
        aria-label={visible ? '隐藏密码' : '显示密码'}
        aria-pressed={visible}
        title={visible ? '隐藏密码' : '显示密码'}
        className="absolute right-2 top-1/2 flex h-6 w-6 -translate-y-1/2 items-center justify-center rounded-full text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:pointer-events-none disabled:opacity-50"
        onClick={(e) => {
          e.preventDefault()
          e.stopPropagation()
          setVisible((v) => !v)
        }}
        disabled={props.disabled}
      >
        {visible ? <EyeOff className="h-4 w-4" aria-hidden="true" /> : <Eye className="h-4 w-4" aria-hidden="true" />}
      </button>
    </div>
  )
}
