'use client'

import { useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import { toast } from 'sonner'
import { Camera, Loader2, Save } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { authApi } from '@/lib/auth'
import { cn } from '@/lib/utils'
import { fileApi } from '@/modules/file/file.api'
import { useAuthStore } from '@/stores/auth'
import { ProfileSection } from './ProfileSection'

interface ProfileFormState {
  nickname: string
  mobile: string
  email: string
  avatar: string
  realName: string
}

interface ProfileInfoFormProps {
  initial: ProfileFormState
  loginName: string
}

/** auth store 在 Providers 中延迟 rehydrate；user 就绪后以 key={user.id} 挂载表单，直接由 props 初始化状态 */
export function ProfileInfoPanel() {
  const user = useAuthStore((s) => s.user)

  if (!user) {
    return (
      <ProfileSection step="01" title="个人资料" description="正在加载账户信息…">
        <p className="text-sm text-muted-foreground">正在加载账户信息…</p>
      </ProfileSection>
    )
  }

  return (
    <ProfileInfoForm
      key={user.id}
      loginName={user.loginName ?? ''}
      initial={{
        nickname: user.nickname ?? '',
        mobile: user.mobile ?? '',
        email: user.email ?? '',
        avatar: user.avatar ?? '',
        realName: user.realName ?? '',
      }}
    />
  )
}

function ProfileInfoForm({ initial, loginName }: ProfileInfoFormProps) {
  const updateUser = useAuthStore((s) => s.updateUser)
  const [form, setForm] = useState<ProfileFormState>(initial)
  const [saving, setSaving] = useState(false)
  const [uploading, setUploading] = useState(false)
  const fileInputRef = useRef<HTMLInputElement>(null)

  const setField = (field: keyof ProfileFormState, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  const handleAvatarSelect = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    if (!file.type.startsWith('image/')) {
      toast.error('请选择图片文件作为头像')
      event.target.value = ''
      return
    }
    try {
      setUploading(true)
      const res = await fileApi.upload(file)
      const url = res.data?.url
      if (!url) throw new Error('上传结果中没有图片地址')
      setField('avatar', url)
      toast.success('头像已上传，点击「保存修改」后生效')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : '头像上传失败')
    } finally {
      setUploading(false)
      event.target.value = ''
    }
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    try {
      setSaving(true)
      // 后端仅对非 null 字段生效并做格式校验；空值一律省略，避免空串触发手机号/邮箱校验失败
      const res = await authApi.updateProfile({
        nickname: form.nickname.trim() || undefined,
        mobile: form.mobile.trim() || undefined,
        email: form.email.trim() || undefined,
        avatar: form.avatar.trim() || undefined,
        realName: form.realName.trim() || undefined,
      })
      updateUser(res.data)
      toast.success('个人信息已保存')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : '保存个人信息失败')
    } finally {
      setSaving(false)
    }
  }

  const displayName = form.nickname || loginName || '当前用户'
  const initialLetter = displayName.trim().charAt(0).toUpperCase() || '?'

  return (
    <ProfileSection step="01" title="个人资料" description="用于展示与联系方式">
      <form onSubmit={handleSubmit} className="flex flex-col gap-5">
          <div className="flex items-center gap-3">
            <div
              role="img"
              aria-label={`${displayName} 的头像`}
              className={cn(
                'flex size-14 shrink-0 items-center justify-center overflow-hidden rounded-full border border-border bg-primary/10 text-xl font-semibold text-primary',
                form.avatar && 'bg-cover bg-center'
              )}
              style={form.avatar ? { backgroundImage: `url("${form.avatar}")` } : undefined}
            >
              {!form.avatar && initialLetter}
            </div>
            <div className="flex min-w-0 flex-1 flex-col items-start gap-1.5">
              <input
                ref={fileInputRef}
                type="file"
                accept="image/*"
                className="hidden"
                onChange={handleAvatarSelect}
              />
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={uploading}
                onClick={() => fileInputRef.current?.click()}
                className="h-7"
              >
                {uploading ? <Loader2 className="size-4 animate-spin" /> : <Camera className="size-4" />}
                上传头像
              </Button>
              <p className="w-full truncate text-xs text-muted-foreground">
                登录账号：<span className="font-medium text-foreground">{loginName}</span> · 不可修改
              </p>
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div className="grid gap-2">
              <Label htmlFor="profile-nickname">昵称</Label>
              <Input
                id="profile-nickname"
                value={form.nickname}
                onChange={(e) => setField('nickname', e.target.value)}
                placeholder="请输入昵称"
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="profile-realName">真实姓名</Label>
              <Input
                id="profile-realName"
                value={form.realName}
                onChange={(e) => setField('realName', e.target.value)}
                placeholder="请输入真实姓名"
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="profile-mobile">手机号</Label>
              <Input
                id="profile-mobile"
                value={form.mobile}
                onChange={(e) => setField('mobile', e.target.value)}
                placeholder="请输入手机号"
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="profile-email">邮箱</Label>
              <Input
                id="profile-email"
                type="email"
                value={form.email}
                onChange={(e) => setField('email', e.target.value)}
                placeholder="请输入邮箱"
              />
            </div>
          </div>
          <div className="flex justify-end border-t border-border pt-4">
          <Button type="submit" disabled={saving}>
            {saving ? <Loader2 className="size-4 animate-spin" /> : <Save className="size-4" />}
            保存修改
          </Button>
          </div>
      </form>
    </ProfileSection>
  )
}
