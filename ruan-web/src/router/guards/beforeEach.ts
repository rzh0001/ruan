/**
 * 简化版路由守卫
 * 专门为Ruan项目适配的路由守卫
 */
import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'

/**
 * 设置简化的路由守卫
 */
export function setupBeforeEachGuard(router: Router): void {
  router.beforeEach(async (to, from, next) => {
    const userStore = useUserStore()
    
    // 白名单路由，不需要登录验证
    const whiteList = ['/login', '/register', '/404', '/403', '/500']
    
    if (whiteList.includes(to.path)) {
      // 如果已登录，访问登录页时重定向到首页
      if (userStore.isLoggedIn && (to.path === '/login' || to.path === '/register')) {
        next('/')
        return
      }
      next()
      return
    }
    
    // 检查是否已登录
    if (!userStore.isLoggedIn) {
      next({
        path: '/login',
        query: { redirect: to.fullPath }
      })
      return
    }
    
    // 如果有token但没有用户信息，尝试获取用户信息
    if (!userStore.userInfo) {
      try {
        await userStore.getCurrentUser()
      } catch (error) {
        console.error('获取用户信息失败：', error)
        userStore.logout()
        next({
          path: '/login',
          query: { redirect: to.fullPath }
        })
        return
      }
    }
    
    next()
  })
}