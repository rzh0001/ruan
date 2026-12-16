'use client'

import { useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import { KeyRound, Loader2, LockKeyhole, ShieldCheck } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { authApi } from '@/lib/auth'
import { ProfileSection } from './ProfileSection'

interface PasswordFormState {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

const emptyForm: PasswordFormState = {
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
}

export function PasswordPanel() {
  const [form, setForm] = useState<PasswordFormState>(emptyForm)
  const [saving, setSaving] = useState(false)

  const setField = (field: keyof PasswordFormState, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  const strength = !form.newPassword
    ? 0
    : form.newPassword.length >= 12
      ? 4
      : form.newPassword.length >= 8
        ? 3
        : form.newPassword.length >= 6
          ? 2
          : 1

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!form.oldPassword || !form.newPassword) {
      toast.error('请填写原密码和新密码')
      return
    }
    if (form.newPassword !== form.confirmPassword) {
      toast.error('两次输入的新密码不一致')
      return
    }
    try {
      setSaving(true)
      await authApi.changePassword({
        oldPassword: form.oldPassword,
        newPassword: form.newPassword,
      })
      setForm(emptyForm)
      toast.success('密码修改成功')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : '密码修改失败')
    } finally {
      setSaving(false)
    }
  }

  return (
    <ProfileSection step="02" title="修改密码" description="留空表示不修改密码">
      <form onSubmit={handleSubmit} className="flex flex-col gap-5">
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="pwd-old">原密码</Label>
            <div className="relative">
              <LockKeyhole className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="pwd-old"
                type="password"
                autoComplete="current-password"
                value={form.oldPassword}
                onChange={(e) => setField('oldPassword', e.target.value)}
                placeholder="请输入原密码"
                className="pl-9"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="pwd-new">新密码</Label>
            <div className="relative">
              <KeyRound className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="pwd-new"
                type="password"
                autoComplete="new-password"
                value={form.newPassword}
                onChange={(e) => setField('newPassword', e.target.value)}
                placeholder="请输入新密码"
                className="pl-9"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="pwd-confirm">确认新密码</Label>
            <div className="relative">
              <ShieldCheck className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="pwd-confirm"
                type="password"
                autoComplete="new-password"
                value={form.confirmPassword}
                onChange={(e) => setField('confirmPassword', e.target.value)}
                placeholder="请再次输入新密码"
                className="pl-9"
              />
            </div>
          </div>
        </div>
        <div className="flex items-center gap-2" aria-label={`密码强度：${strength}`}>
          {[1, 2, 3, 4].map((level) => (
            <span
              key={level}
              className={`h-1 flex-1 rounded-full ${level <= strength ? 'bg-primary' : 'bg-muted'}`}
            />
          ))}
          <span className="w-8 text-right text-xs text-muted-foreground">
            {['弱', '较弱', '中', '强'][strength - 1] ?? '—'}
          </span>
        </div>
        <div className="flex justify-end border-t border-border pt-4">
          <Button type="submit" disabled={saving} className="bg-gradient-to-r from-primary to-primary/80 text-primary-foreground hover:from-primary/90 hover:to-primary/70">
            {saving ? <Loader2 className="size-4 animate-spin" /> : <KeyRound className="size-4" />}
            修改密码
          </Button>
        </div>
      </form>
    </ProfileSection>
  )
}
