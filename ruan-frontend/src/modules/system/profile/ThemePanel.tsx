'use client'

import { Check, Monitor, Moon, Palette, Sun, type LucideIcon } from 'lucide-react'

import { cn } from '@/lib/utils'
import { useThemeStore } from '@/stores/theme'
import type { RadiusMode } from '@/stores/theme'
import type { ColorMode, ThemeId } from '@/stores/theme'
import { ProfileSection } from './ProfileSection'

const themes: { id: ThemeId; label: string; description: string; swatches: string[] }[] = [
  { id: 'default', label: '默认主题', description: '经典蓝白配色', swatches: ['#2563eb', '#ffffff', '#0f172a'] },
  { id: 'linear', label: 'Linear 风格', description: '简洁克制的深色质感', swatches: ['#5e6ad2', '#1c1c1f', '#8a8f98'] },
  { id: 'matrix', label: 'Matrix 绿黑', description: '终端绿黑配色', swatches: ['#22c55e', '#000000', '#14532d'] },
  { id: 'cyber', label: 'Cyber 霓虹', description: '高饱和霓虹配色', swatches: ['#e879f9', '#0f172a', '#22d3ee'] },
  { id: 'natural', label: 'Neutral 中性', description: '柔和中性配色', swatches: ['#737373', '#fafafa', '#262626'] },
]

const modes: { id: ColorMode; label: string; icon: LucideIcon }[] = [
  { id: 'light', label: '浅色', icon: Sun },
  { id: 'dark', label: '深色', icon: Moon },
  { id: 'system', label: '跟随系统', icon: Monitor },
]

const radiusModes: { id: RadiusMode; label: string; description: string }[] = [
  { id: 'sharp', label: '直角', description: '所有元素统一无圆角，硬朗克制' },
  { id: 'round', label: '明显圆角', description: '全站元素统一 12px 圆角' },
]

export function ThemePanel() {
  const themeId = useThemeStore((s) => s.themeId)
  const colorMode = useThemeStore((s) => s.colorMode)
  const radiusMode = useThemeStore((s) => s.radiusMode)
  const setTheme = useThemeStore((s) => s.setTheme)
  const setColorMode = useThemeStore((s) => s.setColorMode)
  const setRadiusMode = useThemeStore((s) => s.setRadiusMode)

  return (
    <ProfileSection step="03" title="外观主题" description="设置立即生效并保存在本机">
      <div className="flex flex-col gap-4">
        <div className="flex flex-col gap-3">
          <div className="flex items-center gap-2 text-sm font-medium">
            <Palette className="size-4 text-muted-foreground" aria-hidden="true" />
            主题风格
          </div>
          <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
            {themes.map((theme) => {
              const active = themeId === theme.id
              return (
                <button
                  key={theme.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setTheme(theme.id)}
                    className={cn(
                      'flex flex-col gap-1.5 rounded-(--radius-ui-card) border p-2.5 text-left transition-colors hover:border-primary/60',
                      active ? 'border-primary bg-primary/5 ring-2 ring-primary/20' : 'border-border bg-background'
                    )}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-medium">{theme.label}</span>
                      {active && <Check className="size-4 text-primary" aria-hidden="true" />}
                    </div>
                    <div className="flex items-center gap-1.5">
                      {theme.swatches.map((color) => (
                        <span
                          key={color}
                          className="size-4 rounded-full border border-black/10"
                          style={{ backgroundColor: color }}
                        />
                      ))}
                    </div>
                    <span className="text-[11px] text-muted-foreground">{theme.description}</span>
                </button>
              )
            })}
          </div>
        </div>

        <div className="flex flex-col gap-3">
          <div className="text-sm font-medium">明暗模式</div>
          <div
            className="inline-flex w-fit rounded-(--radius-ui-btn) border border-border bg-muted/40 p-1"
            role="group"
            aria-label="明暗模式"
          >
            {modes.map((mode) => {
              const Icon = mode.icon
              const active = colorMode === mode.id
              return (
                <button
                  key={mode.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setColorMode(mode.id)}
                  className={cn(
                    'flex items-center gap-2 rounded-(--radius-ui-sm) px-3 py-1.5 text-sm transition-colors',
                    active
                      ? 'bg-background text-foreground shadow-sm'
                      : 'text-muted-foreground hover:text-foreground'
                  )}
                >
                  <Icon className="size-4" aria-hidden="true" />
                  {mode.label}
                </button>
              )
            })}
          </div>
        </div>

        <div className="flex flex-col gap-3">
          <div className="text-sm font-medium">圆角风格</div>
          <div
            className="inline-flex w-fit rounded-(--radius-ui-btn) border border-border bg-muted/40 p-1"
            role="group"
            aria-label="圆角风格"
          >
            {radiusModes.map((radius) => {
              const active = radiusMode === radius.id
              return (
                <button
                  key={radius.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setRadiusMode(radius.id)}
                  title={radius.description}
                  className={cn(
                    'flex items-center gap-2 rounded-(--radius-ui-sm) px-3 py-1.5 text-sm transition-colors',
                    active
                      ? 'bg-background text-foreground shadow-sm'
                      : 'text-muted-foreground hover:text-foreground'
                  )}
                >
                  {radius.label}
                </button>
              )
            })}
          </div>
        </div>
      </div>
    </ProfileSection>
  )
}
