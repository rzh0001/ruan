'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Form, FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'
import type { SysAccount, SysAccountCreateDto, SysAccountUpdateDto } from '../types/account'

// 统一的表单数据类型（密码始终可选，在提交时处理必需性）
const accountFormSchema = z.object({
  loginName: z.string()
    .min(3, '登录名至少3个字符')
    .max(64, '登录名最多64个字符')
    .regex(/^[a-zA-Z0-9_]+$/, '登录名只能包含字母、数字和下划线'),
  password: z.string()
    .max(128, '密码最多128个字符')
    .optional()
    .or(z.literal('')),
  accountType: z.number().min(1).max(2),
  nickname: z.string().max(128, '昵称最多128个字符').optional().or(z.literal('')),
  mobile: z.string()
    .regex(/^$|^1[3-9]\d{9}$/, '手机号格式不正确')
    .optional()
    .or(z.literal('')),
  email: z.string()
    .regex(/^$|^[^\s@]+@[^\s@]+\.[^\s@]+$/, '邮箱格式不正确')
    .max(64, '邮箱最多64个字符')
    .optional()
    .or(z.literal('')),
  realName: z.string().max(50, '真实姓名最多50个字符').optional().or(z.literal('')),
  status: z.number().min(0).max(1),
  remark: z.string().max(255, '备注最多255个字符').optional().or(z.literal('')),
})

type AccountFormData = z.infer<typeof accountFormSchema>

interface AccountFormProps {
  mode: 'create' | 'edit' | 'detail'
  initialData?: SysAccount
  loading?: boolean
  onSubmit?: (data: SysAccountCreateDto | SysAccountUpdateDto) => void
  onCancel?: () => void
}

export function AccountForm({ mode, initialData, loading, onSubmit, onCancel }: AccountFormProps) {
  const isDetail = mode === 'detail'
  const isEdit = mode === 'edit'
  const isCreate = mode === 'create'

  // 使用统一的表单类型
  const form = useForm<AccountFormData>({
    resolver: zodResolver(accountFormSchema),
    defaultValues: {
      loginName: initialData?.loginName || '',
      password: '', // 始终为空字符串，创建时必填，编辑时可选
      accountType: initialData?.accountType || 2,
      nickname: initialData?.nickname || '',
      mobile: initialData?.mobile || '',
      email: initialData?.email || '',
      realName: initialData?.realName || '',
      status: initialData?.status || 1,
      remark: initialData?.remark || '',
    },
  })

  const handleSubmit = (data: AccountFormData) => {
    if (!onSubmit) return

    // 创建时密码必填验证
    if (isCreate && (!data.password || data.password.trim() === '')) {
      form.setError('password', { message: '密码不能为空' })
      return
    }

    // 创建时密码长度验证
    if (isCreate && data.password && data.password.trim().length < 6) {
      form.setError('password', { message: '密码至少6个字符' })
      return
    }

    if (isCreate) {
      const createData: SysAccountCreateDto = {
        loginName: data.loginName.trim(),
        password: data.password?.trim(),
        accountType: data.accountType,
        nickname: data.nickname?.trim() || undefined,
        mobile: data.mobile?.trim() || undefined,
        email: data.email?.trim() || undefined,
        realName: data.realName?.trim() || undefined,
        status: data.status,
        remark: data.remark?.trim() || undefined,
        // 默认值
        avatar: undefined,
        dataScope: 1, // 默认全部数据权限
        activationToken: undefined,
        activationExpired: undefined,
        activationDate: undefined,
        deptId: undefined,
        positionId: undefined,
        isDeptLeader: 0,
      }
      onSubmit(createData)
    } else if (isEdit && initialData) {
      const updateData: SysAccountUpdateDto = {
        id: initialData.id,
        loginName: data.loginName.trim(),
        password: data.password?.trim() || undefined,
        accountType: data.accountType,
        nickname: data.nickname?.trim() || undefined,
        mobile: data.mobile?.trim() || undefined,
        email: data.email?.trim() || undefined,
        realName: data.realName?.trim() || undefined,
        status: data.status,
        remark: data.remark?.trim() || undefined,
        // 保持原有值
        avatar: initialData.avatar,
        dataScope: initialData.dataScope || 1,
        activationToken: initialData.activationToken,
        activationExpired: initialData.activationExpired,
        activationDate: initialData.activationDate,
        deptId: initialData.deptId,
        positionId: initialData.positionId,
        isDeptLeader: initialData.isDeptLeader || 0,
        version: initialData.version || 0,
      }
      onSubmit(updateData)
    }
  }

  // 详情模式 - 只显示数据
  if (isDetail && initialData) {
    return (
      <div className="grid gap-4 py-4">
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">登录名</Label>
          <div className="col-span-3">{initialData.loginName}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">昵称</Label>
          <div className="col-span-3">{initialData.nickname || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">真实姓名</Label>
          <div className="col-span-3">{initialData.realName || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">邮箱</Label>
          <div className="col-span-3">{initialData.email || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">手机号</Label>
          <div className="col-span-3">{initialData.mobile || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">账户类型</Label>
          <div className="col-span-3">{initialData.accountType === 1 ? '管理员' : '普通用户'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">状态</Label>
          <div className="col-span-3">
            <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
              initialData.status === 1 
                ? 'bg-green-100 text-green-800' 
                : 'bg-red-100 text-red-800'
            }`}>
              {initialData.status === 1 ? '启用' : '禁用'}
            </span>
          </div>
        </div>
        {initialData.remark && (
          <div className="grid grid-cols-4 items-center gap-4">
            <Label className="text-center font-medium">备注</Label>
            <div className="col-span-3">{initialData.remark}</div>
          </div>
        )}
        <div className="flex justify-end gap-2 pt-4">
          <Button variant="outline" onClick={onCancel}>
            关闭
          </Button>
        </div>
      </div>
    )
  }

  // 表单模式
  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <FormField
          control={form.control}
          name="loginName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                登录名
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input placeholder="请输入登录名" {...field} disabled={loading} />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="password"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                密码
                {isCreate && <span className="text-red-500 text-xs">●</span>}
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="password" 
                    placeholder={isEdit ? "留空表示不修改密码" : "请输入密码"} 
                    {...field} 
                    disabled={loading} 
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="accountType"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                账户类型
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <Select onValueChange={(value) => field.onChange(parseInt(value))} value={field.value.toString()}>
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择账户类型" />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem value="1">管理员</SelectItem>
                    <SelectItem value="2">普通用户</SelectItem>
                  </SelectContent>
                </Select>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="nickname"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                昵称
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input placeholder="请输入昵称" {...field} disabled={loading} />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="realName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                真实姓名
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input placeholder="请输入真实姓名" {...field} disabled={loading} />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="email"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                邮箱
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input type="email" placeholder="请输入邮箱" {...field} disabled={loading} />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="mobile"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                手机号
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input placeholder="请输入手机号" {...field} disabled={loading} />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="status"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                状态
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <Select onValueChange={(value) => field.onChange(parseInt(value))} value={field.value.toString()}>
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择状态" />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem value="1">启用</SelectItem>
                    <SelectItem value="0">禁用</SelectItem>
                  </SelectContent>
                </Select>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="remark"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                备注
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input placeholder="请输入备注" {...field} disabled={loading} />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? (isCreate ? '创建中...' : '保存中...') : (isCreate ? '创建' : '保存')}
          </Button>
        </div>
      </form>
    </Form>
  )
}