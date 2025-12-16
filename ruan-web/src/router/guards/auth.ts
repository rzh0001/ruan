/**
 * 认证路由守卫
 * 处理登录状态检查和权限验证
 */
import type { Router } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

/**
 * 设置认证守卫
 * @param router 路由实例
 */
export function setupAuthGuard(router: Router) {
  router.beforeEach(async (to, from, next) => {
    const userStore = useUserStore()
    
    // 白名单路由，不需要登录验证
    const whiteList = ['/login', '/register', '/404', '/403']
    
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
      ElMessage.warning('请先登录')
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
        ElMessage.error('登录状态已过期，请重新登录')
        userStore.logout()
        next({
          path: '/login',
          query: { redirect: to.fullPath }
        })
        return
      }
    }
    
    // 检查路由权限
    if (to.meta?.requiresPermission) {
      const permission = to.meta.requiresPermission as string
      if (!userStore.hasPermission(permission)) {
        ElMessage.error('没有权限访问该页面')
        next('/403')
        return
      }
    }
    
    // 检查角色权限
    if (to.meta?.requiresRole) {
      const role = to.meta.requiresRole as string
      if (!userStore.hasRole(role)) {
        ElMessage.error('没有权限访问该页面')
        next('/403')
        return
      }
    }
    
    next()
  })
}