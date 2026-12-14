'use client'

import { useEffect, useRef } from 'react'
import { useThemeStore, resolveColorMode } from '@/stores/theme'

export function ThemeProvider({ children }: { children: React.ReactNode }) {
  const themeId = useThemeStore((s) => s.themeId)
  const colorMode = useThemeStore((s) => s.colorMode)
  const radiusMode = useThemeStore((s) => s.radiusMode)
  const initialized = useRef(false)

  useEffect(() => {
    const root = document.documentElement
    const actual = resolveColorMode(colorMode)

    // 设置主题标识
    root.setAttribute('data-theme', themeId)
    // 设置圆角风格标识（sharp=直角，round=明显圆角，在 CSS 中覆盖 --radius）
    root.setAttribute('data-radius', radiusMode)

    // 设置亮/暗模式
    if (actual === 'dark') {
      root.classList.add('dark')
    } else {
      root.classList.remove('dark')
    }

    initialized.current = true
  }, [themeId, colorMode, radiusMode])

  // 监听系统主题变化（system mode 时）
  useEffect(() => {
    if (colorMode !== 'system') return

    const mq = window.matchMedia('(prefers-color-scheme: dark)')
    const handler = (e: MediaQueryListEvent) => {
      const root = document.documentElement
      if (e.matches) {
        root.classList.add('dark')
      } else {
        root.classList.remove('dark')
      }
    }

    mq.addEventListener('change', handler)
    return () => mq.removeEventListener('change', handler)
  }, [colorMode])

  return <>{children}</>
}
