<!--
  403 权限不足页面
-->
<template>
  <div class="exception-container">
    <div class="exception-content">
      <div class="exception-image">
        <div class="error-code">403</div>
      </div>
      <div class="exception-info">
        <h1 class="exception-title">权限不足</h1>
        <p class="exception-description">
          抱歉，您没有权限访问此页面。请联系管理员获取相应权限。
        </p>
        <div class="exception-actions">
          <el-button type="primary" @click="goHome">
            返回首页
          </el-button>
          <el-button @click="goBack">
            返回上页
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

defineOptions({ name: 'Exception403' })

const router = useRouter()

/**
 * 返回首页
 */
const goHome = () => {
  router.push('/')
}

/**
 * 返回上一页
 */
const goBack = () => {
  router.go(-1)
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
  color: #f97316;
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