/**
 * 导航工具函数
 */
import type { RouteLocationNormalized } from 'vue-router'

/**
 * 设置工作标签页（简化版本）
 * @param to 路由对象
 */
export const setWorktab = (to: RouteLocationNormalized): void => {
  // 这里可以实现标签页逻辑，暂时留空
  console.log('设置工作标签页:', to.path)
}