<!--
  500 服务器内部错误页面
-->
<template>
  <div class="exception-container">
    <div class="exception-content">
      <div class="exception-image">
        <div class="error-code">500</div>
      </div>
      <div class="exception-info">
        <h1 class="exception-title">服务器错误</h1>
        <p class="exception-description">
          抱歉，服务器遇到了一些问题。我们正在努力修复，请稍后再试。
        </p>
        <div class="exception-actions">
          <el-button type="primary" @click="refresh">
            刷新页面
          </el-button>
          <el-button @click="goHome">
            返回首页
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

defineOptions({ name: 'Exception500' })

const router = useRouter()

/**
 * 刷新页面
 */
const refresh = () => {
  window.location.reload()
}

/**
 * 返回首页
 */
const goHome = () => {
  router.push('/')
}
</script>

<style scoped>
.exception-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f9fafb;
}

.exception-content {
  text-align: center;
}

.exception-image {
  margin-bottom: 2rem;
}

.error-code {
  font-size: 6rem;
  font-weight: bold;
  color: #ef4444;
  margin-bottom: 1rem;
}

.exception-info {
  max-width: 28rem;
  margin: 0 auto;
}

.exception-title {
  font-size: 1.5rem;
  font-weight: bold;
  color: #1f2937;
  margin-bottom: 1rem;
}

.exception-description {
  color: #6b7280;
  margin-bottom: 2rem;
  line-height: 1.6;
}

.exception-actions {
  display: flex;
  gap: 1rem;
  justify-content: center;
}
</style>