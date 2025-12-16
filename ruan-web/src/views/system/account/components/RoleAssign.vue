<!--
  角色分配组件
  用于为账户分配角色
-->
<template>
  <el-dialog
    :model-value="visible"
    title="分配角色"
    width="500px"
    @update:model-value="handleClose"
    @close="handleClose"
  >
    <div v-loading="loading">
      <el-checkbox-group v-model="selectedRoles">
        <div class="role-list">
          <el-checkbox
            v-for="role in roleList"
            :key="role.id"
            :value="role.id"
            class="role-item"
          >
            <div class="role-info">
              <div class="role-name">{{ role.roleName }}</div>
              <div class="role-desc">{{ role.description || '暂无描述' }}</div>
            </div>
          </el-checkbox>
        </div>
      </el-checkbox-group>
    </div>
    
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">
          确定
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import * as accountApi from '@/api/system/account'

defineOptions({ name: 'RoleAssign' })

interface Props {
  visible: boolean
  accountId: number
}

interface Emits {
  (e: 'update:visible', value: boolean): void
  (e: 'success'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 响应式数据
const loading = ref(false)
const saving = ref(false)
const roleList = ref<any[]>([])
const selectedRoles = ref<number[]>([])

/**
 * 关闭对话框
 */
const handleClose = () => {
  emit('update:visible', false)
  selectedRoles.value = []
}

/**
 * 获取角色列表
 */
const getRoleList = async () => {
  try {
    loading.value = true
    // TODO: 调用角色列表API
    // const response = await roleApi.getRoleList()
    // roleList.value = response.data
    
    // 模拟数据
    roleList.value = [
      { id: 1, roleName: '管理员', description: '系统管理员，拥有所有权限' },
      { id: 2, roleName: '普通用户', description: '普通用户，基础权限' },
      { id: 3, roleName: '审核员', description: '负责内容审核' }
    ]
  } catch (error) {
    console.error('获取角色列表失败：', error)
    ElMessage.error('获取角色列表失败')
  } finally {
    loading.value = false
  }
}

/**
 * 获取账户当前角色
 */
const getAccountRoles = async () => {
  if (!props.accountId) return
  
  try {
    const response = await accountApi.getAccountRoles(props.accountId)
    selectedRoles.value = response.data
  } catch (error) {
    console.error('获取账户角色失败：', error)
  }
}

/**
 * 提交角色分配
 */
const handleSubmit = async () => {
  try {
    saving.value = true
    await accountApi.assignAccountRoles(props.accountId, selectedRoles.value)
    ElMessage.success('角色分配成功')
    emit('success')
  } catch (error) {
    console.error('角色分配失败：', error)
  } finally {
    saving.value = false
  }
}

// 监听对话框显示状态
watch(
  () => props.visible,
  (visible) => {
    if (visible) {
      getRoleList()
      getAccountRoles()
    }
  }
)

// 初始化
onMounted(() => {
  getRoleList()
})
</script>

<style scoped>
.role-list {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.role-item {
  width: 100%;
  padding: 0.75rem;
  border: 1px solid #e5e7eb;
  border-radius: 0.5rem;
  transition: border-color 0.2s;
}

.role-item:hover {
  border-color: #93c5fd;
}

.role-info {
  margin-left: 0.5rem;
}

.role-name {
  font-weight: 500;
  color: #1f2937;
}

.role-desc {
  font-size: 0.875rem;
  color: #6b7280;
  margin-top: 0.25rem;
}

.dialog-footer {
  text-align: right;
}
</style>