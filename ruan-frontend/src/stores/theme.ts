import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export type ThemeId = 'default' | 'linear' | 'matrix' | 'cyber' | 'natural'
export type ColorMode = 'light' | 'dark' | 'system'
/** 圆角风格：theme=跟随主题，sharp=全直角，soft=小圆角，rounded=大圆角 */
export type RadiusMode = 'theme' | 'sharp' | 'soft' | 'rounded'

interface ThemeState {
  themeId: ThemeId
  colorMode: ColorMode
  radiusMode: RadiusMode
  setTheme: (themeId: ThemeId) => void
  setColorMode: (mode: ColorMode) => void
  setRadiusMode: (mode: RadiusMode) => void
}

export const useThemeStore = create<ThemeState>()(
  persist(
    (set) => ({
      themeId: 'default',
      colorMode: 'light',
      radiusMode: 'theme',
      setTheme: (themeId) => set({ themeId }),
      setColorMode: (colorMode) => set({ colorMode }),
      setRadiusMode: (radiusMode) => set({ radiusMode }),
    }),
    { name: 'theme-preference' }
  )
)

/** 工具函数：将 ColorMode 解析为实际 light/dark */
export function resolveColorMode(mode: ColorMode): 'light' | 'dark' {
  if (mode === 'system') {
    if (typeof window === 'undefined') return 'light'
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
  }
  return mode
}
