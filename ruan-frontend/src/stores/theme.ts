import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export type ThemeId = 'default' | 'linear' | 'matrix' | 'cyber' | 'natural'
export type ColorMode = 'light' | 'dark' | 'system'

interface ThemeState {
  themeId: ThemeId
  colorMode: ColorMode
  setTheme: (themeId: ThemeId) => void
  setColorMode: (mode: ColorMode) => void
}

export const useThemeStore = create<ThemeState>()(
  persist(
    (set) => ({
      themeId: 'default',
      colorMode: 'light',
      setTheme: (themeId) => set({ themeId }),
      setColorMode: (colorMode) => set({ colorMode }),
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
