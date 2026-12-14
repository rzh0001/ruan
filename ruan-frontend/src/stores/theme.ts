import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export type ThemeId = 'default' | 'linear' | 'matrix' | 'cyber' | 'natural'
export type ColorMode = 'light' | 'dark' | 'system'
/** 圆角风格：sharp=全直角，round=明显圆角 */
export type RadiusMode = 'sharp' | 'round'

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
      radiusMode: 'round',
      setTheme: (themeId) => set({ themeId }),
      setColorMode: (colorMode) => set({ colorMode }),
      setRadiusMode: (radiusMode) => set({ radiusMode }),
    }),
    {
      name: 'theme-preference',
      version: 1,
      migrate: (persistedState) => {
        const state = persistedState as Partial<ThemeState>
        return {
          ...state,
          radiusMode: state.radiusMode === 'sharp' ? 'sharp' : 'round',
        } as ThemeState
      },
    }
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
