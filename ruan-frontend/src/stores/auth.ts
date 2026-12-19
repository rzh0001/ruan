import { create } from 'zustand'
import { createJSONStorage, persist } from 'zustand/middleware'
import type { LoginAccount, LoginRes } from '../types/auth'
import { hasPermission, hasRole, isSuperAdmin } from '../lib/permission'
import { authApi } from '../lib/auth'
import { setAuthFailureHandler, setMustChangePasswordHandler } from '../utils/auth-utils'

interface AuthState {
  token: string | null
  user: LoginAccount | null
  isAuthenticated: boolean
  /** 当前会话是否处于「必须先修改密码」状态（登录响应 mustChangePassword，或全局兜底命中拦截） */
  mustChangePassword: boolean
  /** 正在切换的目标部门；两个 DeptSwitcher 实例共享，避免各自维护 busy 状态 */
  switchingDeptId: string | null
  login: (loginRes: LoginRes) => void
  logout: () => void
  updateUser: (user: Partial<LoginAccount>) => void
  /** 设置/清除「必须先修改密码」状态（改密成功后调用 clearMustChangePassword 放行） */
  setMustChangePassword: (required: boolean) => void
  /** 切换开始（在 switchDept 发请求前调用） */
  beginSwitch: (deptId: string) => void
  /** 切换结束（在 switchDept 的 finally 中调用） */
  endSwitch: () => void
  /** 会话级切换当前部门：成功后回写 user（含新数据权限）到 store/persist */
  switchDept: (deptId: string) => Promise<LoginAccount | null>
  /** 是否拥有某一权限码（消费 user.permissions，超管放行） */
  hasPermission: (code: string) => boolean
  /** 是否拥有某一角色（消费 user.roles，超管放行） */
  hasRole: (role: string) => boolean
  /** 是否超级管理员 */
  isSuperAdmin: () => boolean
}

/** 切换部门请求序号：只接受最后一次请求的结果，避免连点/竞态导致旧响应覆盖新会话 */
let switchRequestSeq = 0
/** 正在应用其他窗口的 storage 变更：此时禁止 persist 回写，避免事件自激/级联 */
let syncingFromStorage = false

const TOKEN_COOKIE_MAX_AGE = 30 * 24 * 60 * 60 * 1000

function writeTokenToBrowser(token: string | null) {
  if (typeof window === 'undefined') return
  if (token) {
    localStorage.setItem('token', token)
    const expires = new Date(Date.now() + TOKEN_COOKIE_MAX_AGE)
    document.cookie = `token=${token}; expires=${expires.toUTCString()}; path=/; SameSite=Lax`
  } else {
    localStorage.removeItem('token')
    document.cookie = 'token=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
  }
}

function clearLocalAuth() {
  if (typeof window !== 'undefined') {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    localStorage.removeItem('auth-storage')
    document.cookie = 'token=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
  }
}

/** 单窗口登出：先抓取 token，再清本地状态，最后用该 token 异步通知后端 */
function clearSession() {
  switchRequestSeq++
  // 必须在 clearLocalAuth 之前抓取，否则后端登出请求会因为没有 token 而 401
  const token = useAuthStore.getState().token
  // clearLocalAuth() 会移除 auth-storage；此处 setState 若触发 persist 回写，
  // 会 transient 写回一份已登出的 JSON 并产生第二次 storage 事件，必须抑制。
  syncingFromStorage = true
  try {
    useAuthStore.setState({
      token: null,
      user: null,
      isAuthenticated: false,
      mustChangePassword: false,
      switchingDeptId: null,
    })
  } finally {
    syncingFromStorage = false
  }
  clearLocalAuth()
  void authApi.logout(token ?? undefined).catch(() => {
    // 网络异常不阻塞本地登出；后端会话会自然过期
  })
}

const guardedStorage = createJSONStorage<Pick<AuthState, 'token' | 'user' | 'isAuthenticated' | 'mustChangePassword'>>(
  () => ({
    getItem: (name) => (typeof window === 'undefined' ? null : localStorage.getItem(name)),
    setItem: (name, value) => {
      if (syncingFromStorage) return
      if (typeof window !== 'undefined') localStorage.setItem(name, value)
    },
    removeItem: (name) => {
      if (syncingFromStorage) return
      if (typeof window !== 'undefined') localStorage.removeItem(name)
    },
  })
)

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      user: null,
      isAuthenticated: false,
      mustChangePassword: false,
      switchingDeptId: null,

      login: (loginRes: LoginRes) => {
        switchRequestSeq++
        writeTokenToBrowser(loginRes.accessToken)
        set({
          token: loginRes.accessToken,
          user: loginRes.account,
          isAuthenticated: true,
          mustChangePassword: loginRes.mustChangePassword === true,
          switchingDeptId: null,
        })
      },

      logout: () => {
        // 同步清理，保证 UI 立即响应；后端登出异步执行
        clearSession()
      },

      updateUser: (userData: Partial<LoginAccount>) => {
        const currentUser = get().user
        if (!currentUser) return
        set({ user: { ...currentUser, ...userData } })
      },

      setMustChangePassword: (required: boolean) => {
        set({ mustChangePassword: required })
      },

      beginSwitch: (deptId: string) => {
        set({ switchingDeptId: deptId })
      },

      endSwitch: () => {
        set({ switchingDeptId: null })
      },

      switchDept: async (deptId: string) => {
        const seq = ++switchRequestSeq
        // 单一来源的 busy 状态：两个 DeptSwitcher 实例都订阅它。
        get().beginSwitch(deptId)
        try {
          const res = await authApi.switchDept({ deptId })
          const account = res.data
          // 已有更新的切换请求 / 跨窗口变更 / 已登出：丢弃过期响应，绝不写回会话
          if (seq !== switchRequestSeq || !get().isAuthenticated || !get().user) {
            return null
          }
          get().updateUser(account)
          return account
        } finally {
          // 只清除属于自己的 busy 标记，避免旧请求结束时清掉新请求的进行中状态。
          // 若 seq 已失效（跨窗口变更/登出/新切换），对应流程已主动清空该字段。
          if (seq === switchRequestSeq) get().endSwitch()
        }
      },

      hasPermission: (code: string) => hasPermission(get().user, code),
      hasRole: (role: string) => hasRole(get().user, role),
      isSuperAdmin: () => isSuperAdmin(get().user),
    }),
    {
      name: 'auth-storage',
      storage: guardedStorage,
      // SSR 与首屏客户端渲染都使用默认 state，挂载后由 Providers 统一 rehydrate，避免 hydration mismatch
      skipHydration: true,
      partialize: (state) => ({
        token: state.token,
        user: state.user,
        isAuthenticated: state.isAuthenticated,
        mustChangePassword: state.mustChangePassword,
      }),
    }
  )
)

// 401 由 API 客户端统一处理：handleAuthFailure 先 clearAuthData() 移除 auth-storage，
// 这里同步清内存会话时必须抑制 persist 回写，否则会把一份 transient 的登出 JSON 写回去。
setAuthFailureHandler(() => {
  switchRequestSeq++
  syncingFromStorage = true
  try {
    useAuthStore.setState({
      token: null,
      user: null,
      isAuthenticated: false,
      mustChangePassword: false,
      switchingDeptId: null,
    })
  } finally {
    syncingFromStorage = false
  }
})

// 任意接口被 MustChangePasswordInterceptor 拦截时（业务异常文案含「必须先修改密码」），
// 把会话标记为强制改密，由全局弹窗引导改密；不清理会话（token 仍有效，仅受限）。
setMustChangePasswordHandler(() => {
  if (!useAuthStore.getState().isAuthenticated) return
  useAuthStore.setState({ mustChangePassword: true })
})

/**
 * 应用其他窗口发来的 auth-storage 变更（供 DeptSwitcher 的 storage 监听调用）。
 * 返回 true 表示变更被接受；返回 false 表示值无法解析或不是登录态变更。
 */
export function applyAuthStorageChange(raw: string | null): boolean {
  try {
    if (raw === null) {
      // 接受变更 = 使本窗口所有在途切换失效，旧响应不得覆盖更新后的跨窗口状态
      switchRequestSeq++
      syncingFromStorage = true
      useAuthStore.setState({
        token: null,
        user: null,
        isAuthenticated: false,
        mustChangePassword: false,
        switchingDeptId: null,
      })
      writeTokenToBrowser(null)
      return true
    }
    const parsed = JSON.parse(raw) as {
      state?: Pick<AuthState, 'token' | 'user' | 'isAuthenticated' | 'mustChangePassword'>
    }
    const state = parsed?.state
    if (!state || !('isAuthenticated' in state)) return false
    switchRequestSeq++
    syncingFromStorage = true
    useAuthStore.setState({
      token: state.token ?? null,
      user: state.user ?? null,
      isAuthenticated: Boolean(state.isAuthenticated),
      mustChangePassword: Boolean(state.mustChangePassword),
      switchingDeptId: null,
    })
    writeTokenToBrowser(state.token ?? null)
    return true
  } catch {
    return false
  } finally {
    syncingFromStorage = false
  }
}

export { clearSession }
