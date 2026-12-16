'use client'

import { useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import { toast } from 'sonner'
import { Camera, Contact, Loader2, Mail, Phone, Save, UserRound } from 'lucide-react'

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

function ProfileInfoForm({ initial }: ProfileInfoFormProps) {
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

  return (
    <ProfileSection step="01" title="个人资料" description="用于展示与联系方式">
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        {/* 头像上传：紧凑单行，身份信息已在左侧账户卡展示，此处不重复 */}
        <div className="flex items-center gap-3 rounded-(--radius-ui-card) border border-border bg-muted/30 px-4 py-2.5">
          <div
            role="img"
            aria-label="头像预览"
            className={cn(
              'flex size-9 shrink-0 items-center justify-center overflow-hidden rounded-full bg-primary/10 text-primary',
              form.avatar && 'bg-cover bg-center'
            )}
            style={form.avatar ? { backgroundImage: `url("${form.avatar}")` } : undefined}
          >
            {!form.avatar && <Camera className="size-4" aria-hidden="true" />}
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-sm font-medium text-foreground">头像</p>
            <p className="truncate text-[11px] text-muted-foreground">建议正方形图片，保存后生效</p>
          </div>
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
          >
            {uploading ? <Loader2 className="size-4 animate-spin" /> : <Camera className="size-4" />}
            上传
          </Button>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <div className="grid gap-2">
            <Label htmlFor="profile-nickname">昵称</Label>
            <div className="relative">
              <UserRound className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="profile-nickname"
                value={form.nickname}
                onChange={(e) => setField('nickname', e.target.value)}
                placeholder="请输入昵称"
                className="pl-9"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="profile-realName">真实姓名</Label>
            <div className="relative">
              <Contact className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="profile-realName"
                value={form.realName}
                onChange={(e) => setField('realName', e.target.value)}
                placeholder="请输入真实姓名"
                className="pl-9"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="profile-mobile">手机号</Label>
            <div className="relative">
              <Phone className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="profile-mobile"
                value={form.mobile}
                onChange={(e) => setField('mobile', e.target.value)}
                placeholder="请输入手机号"
                className="pl-9"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="profile-email">邮箱</Label>
            <div className="relative">
              <Mail className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="profile-email"
                type="email"
                value={form.email}
                onChange={(e) => setField('email', e.target.value)}
                placeholder="请输入邮箱"
                className="pl-9"
              />
            </div>
          </div>
        </div>
        <div className="flex items-center justify-between gap-3 border-t border-border pt-3">
          <span className="text-xs text-muted-foreground">
            <span className="font-semibold text-primary">提示</span> · 修改后点击保存即时生效
          </span>
          <Button type="submit" disabled={saving} className="bg-gradient-to-r from-primary to-primary/80 text-primary-foreground hover:from-primary/90 hover:to-primary/70">
            {saving ? <Loader2 className="size-4 animate-spin" /> : <Save className="size-4" />}
            保存修改
          </Button>
        </div>
      </form>
    </ProfileSection>
  )
}
