import { create } from 'zustand'
import { persist } from 'zustand/middleware'

interface PmProjectState {
  /** 当前 PM 上下文项目 ID（仅 PM 应用内生效） */
  currentProjectId: string | null
  setCurrentProject: (projectId: string | null) => void
  reset: () => void
}

export const usePmProjectStore = create<PmProjectState>()(
  persist(
    (set) => ({
      currentProjectId: null,
      setCurrentProject: (projectId) => set({ currentProjectId: projectId }),
      reset: () => set({ currentProjectId: null }),
    }),
    { name: 'pm-project-storage' },
  ),
)
