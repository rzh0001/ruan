'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { DictLabel } from '@/modules/commons/components/DictLabel'
import { TextField, NumberField, TextareaField, DictSelectField } from '@/modules/commons/components/FormField'
import { ACCOUNT_DICT_CODES, COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
import type { SysAccount, AccountCreateDto, AccountUpdateDto } from './account.types'

// 表单验证Schema
const accountSchema = z.object({
  loginName: z.string().max(64, '登录账号长度不能超过64个字符').min(1, '登录账号不能为空'),
  password: z.string().max(128, '密码长度不能超过128个字符').optional(),
  accountType: z.number().min(1, '账户类型不能为空'),
  nickname: z.string().max(128, '昵称长度不能超过128个字符').optional(),
  mobile: z.string().max(32, '手机电话长度不能超过32个字符').optional(),
  email: z.string().max(64, '邮件长度不能超过64个字符').optional(),
  avatar: z.string().max(256, '账户头像长度不能超过256个字符').optional(),
  dataScope: z.number().optional(),
  status: z.number().min(1, '数据状态不能为空'),
  remark: z.string().max(255, '备注长度不能超过255个字符').optional(),
  activationToken: z.string().max(64, '激活链接长度不能超过64个字符').optional(),
  activationExpired: z.string().optional(),
  activationDate: z.string().optional(),
  deptId: z.number().optional(),
  positionId: z.number().optional(),
  realName: z.string().max(50, '真实姓名长度不能超过50个字符').optional(),
  isDeptLeader: z.number().optional(),
})

type AccountFormData = z.infer<typeof accountSchema>

interface AccountFormProps {
  initialData?: SysAccount
  defaultParentId?: number
  onSubmit: (data: AccountCreateDto | AccountUpdateDto) => void
  onCancel: () => void
  loading?: boolean
  mode?: 'create' | 'edit' | 'detail'
}

export function AccountForm({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false,
  mode = 'create'
}: AccountFormProps) {
  const form = useForm<AccountFormData>({
    resolver: zodResolver(accountSchema),
    defaultValues: {
      loginName: initialData?.loginName || '',
      password: '',
      accountType: initialData?.accountType || 1,
      nickname: initialData?.nickname || '',
      mobile: initialData?.mobile || '',
      email: initialData?.email || '',
      avatar: initialData?.avatar || '',
      dataScope: initialData?.dataScope || 1,
      status: initialData?.status || 1,
      remark: initialData?.remark || '',
      activationToken: initialData?.activationToken || '',
      activationExpired: initialData?.activationExpired || '',
      activationDate: initialData?.activationDate || '',
      deptId: initialData?.deptId || 0,
      positionId: initialData?.positionId || 0,
      realName: initialData?.realName || '',
      isDeptLeader: initialData?.isDeptLeader || 0,
    },
  })

  // 计算模式
  const isCreate = mode === 'create'
  const isEdit = mode === 'edit'
  const isDetail = mode === 'detail'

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
      const createData: AccountCreateDto = {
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
      const updateData: AccountUpdateDto = {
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
          <div className="col-span-3">
            <DictLabel 
              dictCode={ACCOUNT_DICT_CODES.ACCOUNT_TYPE} 
              value={initialData.accountType}
              mode="badge"
              useTagColor={true}
            />
          </div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">状态</Label>
          <div className="col-span-3">
            <DictLabel 
              dictCode={COMMON_DICT_CODES.ENABLE_DISABLE} 
              value={initialData.status}
              mode="badge"
              useTagColor={true}
            />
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
        <TextField
          control={form.control}
          name="loginName"
          label="登录账号"
          required
          placeholder="请输入登录账号"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="password"
          label="密码"
          type="password"
          placeholder="请输入密码"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="accountType"
          label="账户类型"
          required
          dictCode={ACCOUNT_DICT_CODES.ACCOUNT_TYPE}
          valueType="number"
          placeholder="请选择账户类型"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="nickname"
          label="昵称"
          placeholder="请输入昵称"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="mobile"
          label="手机电话"
          placeholder="请输入手机电话"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="email"
          label="邮件"
          type="email"
          placeholder="请输入邮件"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="avatar"
          label="账户头像"
          placeholder="请输入账户头像"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="dataScope"
          label="数据权限范围"
          dictCode={ACCOUNT_DICT_CODES.DATA_SCOPE}
          valueType="number"
          placeholder="请选择数据权限范围"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="status"
          label="状态"
          required
          dictCode={COMMON_DICT_CODES.ENABLE_DISABLE}
          valueType="number"
          placeholder="请选择状态"
          disabled={loading}
        />
        
        <TextareaField
          control={form.control}
          name="remark"
          label="备注"
          placeholder="请输入备注"
          rows={3}
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="activationToken"
          label="激活链接"
          placeholder="请输入激活链接"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="activationExpired"
          label="过期时间"
          type="datetime-local"
          placeholder="请选择过期时间"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="activationDate"
          label="激活时间"
          type="datetime-local"
          placeholder="请选择激活时间"
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="deptId"
          label="所属部门ID"
          placeholder="请输入所属部门ID"
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="positionId"
          label="职位ID"
          placeholder="请输入职位ID"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="realName"
          label="真实姓名"
          placeholder="请输入真实姓名"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="isDeptLeader"
          label="是否部门主管"
          dictCode={COMMON_DICT_CODES.YES_NO}
          valueType="number"
          placeholder="请选择是否部门主管"
          disabled={loading}
        />

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}