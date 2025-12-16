/**
 * 用户状态管理
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { UserInfo, LoginRes } from '@/api/types/auth'
import * as authApi from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref<string>('')
  const userInfo = ref<UserInfo | null>(null)
  
  // 计算属性
  const isLoggedIn = computed(() => !!token.value)
  const username = computed(() => userInfo.value?.loginName || '')
  const nickname = computed(() => userInfo.value?.nickname || '')
  const avatar = computed(() => userInfo.value?.avatar || '')
  const roles = computed(() => userInfo.value?.roles || [])
  const permissions = computed(() => userInfo.value?.permissions || [])
  
  /**
   * 设置用户信息
   * @param loginRes 登录响应数据
   */
  const setUserInfo = (loginRes: LoginRes) => {
    token.value = loginRes.accessToken
    userInfo.value = loginRes.userInfo
  }
  
  /**
   * 清除用户信息
   */
  const clearUserInfo = () => {
    token.value = ''
    userInfo.value = null
  }
  
  /**
   * 登录
   * @param loginData 登录数据
   */
  const login = async (loginData: any) => {
    try {
      const response = await authApi.login(loginData)
      setUserInfo(response.data)
      return response
    } catch (error) {
      throw error
    }
  }
  
  /**
   * 邮箱登录
   * @param loginData 登录数据
   */
  const loginByEmail = async (loginData: any) => {
    try {
      const response = await authApi.loginByEmail(loginData)
      setUserInfo(response.data)
      return response
    } catch (error) {
      throw error
    }
  }
  
  /**
   * 退出登录
   */
  const logout = async () => {
    try {
      await authApi.logout()
    } catch (error) {
      console.error('退出登录失败：', error)
    } finally {
      clearUserInfo()
    }
  }
  
  /**
   * 获取当前用户信息
   */
  const getCurrentUser = async () => {
    try {
      const response = await authApi.getCurrentUser()
      userInfo.value = response.data
      return response
    } catch (error) {
      throw error
    }
  }
  
  /**
   * 检查是否有指定权限
   * @param permission 权限标识
   */
  const hasPermission = (permission: string): boolean => {
    return permissions.value.includes(permission)
  }
  
  /**
   * 检查是否有指定角色
   * @param role 角色标识
   */
  const hasRole = (role: string): boolean => {
    return roles.value.includes(role)
  }
  
  return {
    // 状态
    token,
    userInfo,
    
    // 计算属性
    isLoggedIn,
    username,
    nickname,
    avatar,
    roles,
    permissions,
    
    // 方法
    setUserInfo,
    clearUserInfo,
    login,
    loginByEmail,
    logout,
    getCurrentUser,
    hasPermission,
    hasRole
  }
}, {
  persist: {
    key: 'user-store',
    storage: localStorage,
    paths: ['token', 'userInfo']
  }
})