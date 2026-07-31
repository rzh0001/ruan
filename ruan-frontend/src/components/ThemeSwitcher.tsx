'use client'

import { Palette, Sun, Moon, Monitor } from 'lucide-react'
import { useThemeStore } from '@/stores/theme'
import type { ThemeId, ColorMode } from '@/stores/theme'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'

const themes: { id: ThemeId; label: string }[] = [
  { id: 'default', label: '默认主题' },
  { id: 'linear', label: 'Linear 风格' },
  { id: 'matrix', label: 'Matrix 绿黑' },
  { id: 'cyber', label: 'Cyber 霓虹' },
  { id: 'natural', label: 'Neutral 中性' },
]

const modes: { id: ColorMode; icon: React.ReactNode; label: string }[] = [
  { id: 'light', icon: <Sun className="h-4 w-4" />, label: '浅色' },
  { id: 'dark', icon: <Moon className="h-4 w-4" />, label: '深色' },
  { id: 'system', icon: <Monitor className="h-4 w-4" />, label: '跟随系统' },
]

export function ThemeSwitcher() {
  const themeId = useThemeStore((s) => s.themeId)
  const colorMode = useThemeStore((s) => s.colorMode)
  const setTheme = useThemeStore((s) => s.setTheme)
  const setColorMode = useThemeStore((s) => s.setColorMode)

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="sm" className="flex items-center gap-1">
          <Palette className="h-4 w-4" />
          <span className="hidden sm:inline text-xs">
            {themes.find((t) => t.id === themeId)?.label ?? '主题'}
          </span>
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-44">
        {/* 主题选择 */}
        <DropdownMenuRadioGroup
          value={themeId}
          onValueChange={(val) => setTheme(val as ThemeId)}
        >
          {themes.map((t) => (
            <DropdownMenuRadioItem key={t.id} value={t.id}>
              {t.label}
            </DropdownMenuRadioItem>
          ))}
        </DropdownMenuRadioGroup>

        <DropdownMenuSeparator />

        {/* 亮/暗模式选择 */}
        <DropdownMenuRadioGroup
          value={colorMode}
          onValueChange={(val) => setColorMode(val as ColorMode)}
        >
          {modes.map((m) => (
            <DropdownMenuRadioItem key={m.id} value={m.id}>
              <span className="flex items-center gap-2">
                {m.icon}
                {m.label}
              </span>
            </DropdownMenuRadioItem>
          ))}
        </DropdownMenuRadioGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
