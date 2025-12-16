<!--
  登录页面
  支持用户名密码登录和邮箱验证码登录
-->
<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <h2 class="login-title">欢迎登录</h2>
        <p class="login-subtitle">Ruan 管理系统</p>
      </div>

      <el-tabs v-model="activeTab" class="login-tabs">
        <!-- 用户名密码登录 -->
        <el-tab-pane label="账号登录" name="password">
          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            class="login-form"
            @keyup.enter="handlePasswordLogin"
          >
            <el-form-item prop="loginName">
              <el-input
                v-model="passwordForm.loginName"
                placeholder="请输入用户名"
                size="large"
                prefix-icon="User"
                clearable
              />
            </el-form-item>
            
            <el-form-item prop="password">
              <el-input
                v-model="passwordForm.password"
                type="password"
                placeholder="请输入密码"
                size="large"
                prefix-icon="Lock"
                show-password
                clearable
              />
            </el-form-item>
            
            <el-form-item>
              <el-button
                type="primary"
                size="large"
                class="login-btn"
                :loading="passwordLoading"
                @click="handlePasswordLogin"
              >
                登录
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 邮箱验证码登录 -->
        <el-tab-pane label="邮箱登录" name="email">
          <el-form
            ref="emailFormRef"
            :model="emailForm"
            :rules="emailRules"
            class="login-form"
            @keyup.enter="handleEmailLogin"
          >
            <el-form-item prop="email">
              <el-input
                v-model="emailForm.email"
                placeholder="请输入邮箱"
                size="large"
                prefix-icon="Message"
                clearable
              />
            </el-form-item>
            
            <el-form-item prop="code">
              <div class="code-input-group">
                <el-input
                  v-model="emailForm.code"
                  placeholder="请输入验证码"
                  size="large"
                  prefix-icon="Key"
                  clearable
                />
                <el-button
                  size="large"
                  :disabled="codeDisabled"
                  @click="sendCode"
                >
                  {{ codeText }}
                </el-button>
              </div>
            </el-form-item>
            
            <el-form-item>
              <el-button
                type="primary"
                size="large"
                class="login-btn"
                :loading="emailLoading"
                @click="handleEmailLogin"
              >
                登录
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="login-footer">
        <el-link type="primary" @click="goToRegister">
          还没有账号？立即注册
        </el-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import type { LoginByPasswordReq, LoginByEmailReq } from '@/api/types/auth'

defineOptions({ name: 'LoginPage' })

const router = useRouter()
const userStore = useUserStore()

// 表单引用
const passwordFormRef = ref<FormInstance>()
const emailFormRef = ref<FormInstance>()

// 当前激活的标签页
const activeTab = ref('password')

// 加载状态
const passwordLoading = ref(false)
const emailLoading = ref(false)

// 验证码相关
const codeDisabled = ref(false)
const countdown = ref(0)

// 用户名密码登录表单
const passwordForm = reactive<LoginByPasswordReq>({
  loginName: '',
  password: ''
})

// 邮箱登录表单
const emailForm = reactive<LoginByEmailReq>({
  email: '',
  code: ''
})

// 表单验证规则
const passwordRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度为3-20个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为6-20个字符', trigger: 'blur' }
  ]
}

const emailRules: FormRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为6位数字', trigger: 'blur' }
  ]
}

// 验证码按钮文本
const codeText = computed(() => {
  return countdown.value > 0 ? `${countdown.value}s后重发` : '发送验证码'
})

/**
 * 用户名密码登录
 */
const handlePasswordLogin = async () => {
  if (!passwordFormRef.value) return
  
  try {
    await passwordFormRef.value.validate()
    passwordLoading.value = true
    
    await userStore.login(passwordForm)
    ElMessage.success('登录成功')
    
    // 跳转到首页或之前访问的页面
    const redirect = router.currentRoute.value.query.redirect as string
    router.push(redirect || '/')
  } catch (error) {
    console.error('登录失败：', error)
  } finally {
    passwordLoading.value = false
  }
}

/**
 * 邮箱验证码登录
 */
const handleEmailLogin = async () => {
  if (!emailFormRef.value) return
  
  try {
    await emailFormRef.value.validate()
    emailLoading.value = true
    
    await userStore.loginByEmail(emailForm)
    ElMessage.success('登录成功')
    
    // 跳转到首页或之前访问的页面
    const redirect = router.currentRoute.value.query.redirect as string
    router.push(redirect || '/')
  } catch (error) {
    console.error('登录失败：', error)
  } finally {
    emailLoading.value = false
  }
}

/**
 * 发送验证码
 */
const sendCode = async () => {
  if (!emailForm.email) {
    ElMessage.warning('请先输入邮箱')
    return
  }
  
  // 验证邮箱格式
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(emailForm.email)) {
    ElMessage.warning('请输入正确的邮箱格式')
    return
  }
  
  try {
    // TODO: 调用发送验证码API
    ElMessage.success('验证码已发送')
    
    // 开始倒计时
    codeDisabled.value = true
    countdown.value = 60
    
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) {
        clearInterval(timer)
        codeDisabled.value = false
      }
    }, 1000)
  } catch (error) {
    console.error('发送验证码失败：', error)
  }
}

/**
 * 跳转到注册页面
 */
const goToRegister = () => {
  router.push('/register')
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #eff6ff 0%, #e0e7ff 100%);
}

.login-box {
  width: 100%;
  max-width: 28rem;
  padding: 2rem;
  background-color: white;
  border-radius: 0.5rem;
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
}

.login-header {
  text-align: center;
  margin-bottom: 2rem;
}

.login-title {
  font-size: 1.5rem;
  font-weight: bold;
  color: #1f2937;
  margin-bottom: 0.5rem;
}

.login-subtitle {
  color: #6b7280;
}

.login-tabs {
  margin-bottom: 1.5rem;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.login-btn {
  width: 100%;
}

.code-input-group {
  display: flex;
  gap: 0.5rem;
}

.code-input-group .el-input {
  flex: 1;
}

.login-footer {
  text-align: center;
  margin-top: 1.5rem;
}
</style>