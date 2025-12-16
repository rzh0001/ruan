import { AppRouteRecordRaw } from '@/utils/router'

/**
 * 静态路由配置（不需要权限就能访问的路由）
 *
 * 属性说明：
 * isHideTab: true 表示不在标签页中显示
 *
 * 注意事项：
 * 1、path、name 不要和动态路由冲突，否则会导致路由冲突无法访问
 * 2、静态路由不管是否登录都可以访问
 */
export const staticRoutes: AppRouteRecordRaw[] = [
  {
    path: '/',
    name: 'Home',
    redirect: '/system/account'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/login.vue'),
    meta: { title: '登录', isHideTab: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/register.vue'),
    meta: { title: '注册', isHideTab: true }
  },
  {
    path: '/system',
    name: 'System',
    redirect: '/system/account',
    meta: { title: '系统管理' },
    children: [
      {
        path: '/system/account',
        name: 'SystemAccount',
        component: () => import('@/views/system/account/index.vue'),
        meta: { title: '账户管理' }
      }
    ]
  },
  {
    path: '/403',
    name: 'Exception403',
    component: () => import('@/views/exception/403.vue'),
    meta: { title: '403', isHideTab: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'Exception404',
    component: () => import('@/views/exception/404.vue'),
    meta: { title: '404', isHideTab: true }
  },
  {
    path: '/500',
    name: 'Exception500',
    component: () => import('@/views/exception/500.vue'),
    meta: { title: '500', isHideTab: true }
  }
]
