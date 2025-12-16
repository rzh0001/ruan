<!--
  账户表单组件
  用于新增和编辑账户信息
-->
<template>
  <el-dialog
    :model-value="visible"
    :title="isEdit ? '编辑账户' : '新增账户'"
    width="600px"
    @update:model-value="handleClose"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="80px"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="登录名" prop="loginName">
            <el-input
              v-model="form.loginName"
              placeholder="请输入登录名"
              :disabled="isEdit"
              clearable
            />
          </el-form-item>
        </el-col>
        
        <el-col :span="12">
          <el-form-item label="昵称" prop="nickname">
            <el-input
              v-model="form.nickname"
              placeholder="请输入昵称"
              clearable
            />
          </el-form-item>
        </el-col>
      </el-row>
      
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="邮箱" prop="email">
            <el-input
              v-model="form.email"
              placeholder="请输入邮箱"
              clearable
            />
          </el-form-item>
        </el-col>
        
        <el-col :span="12" v-if="!isEdit">
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              show-password
              clearable
            />
          </el-form-item>
        </el-col>
      </el-row>
      
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="部门" prop="deptId">
            <el-tree-select
              v-model="form.deptId"
              :data="deptOptions"
              :props="{ label: 'deptName', value: 'id' }"
              placeholder="请选择部门"
              clearable
              check-strictly
            />
          </el-form-item>
        </el-col>
        
        <el-col :span="12">
          <el-form-item label="职位" prop="positionId">
            <el-select
              v-model="form.positionId"
              placeholder="请选择职位"
              clearable
            >
              <el-option
                v-for="item in positionOptions"
                :key="item.id"
                :label="item.positionName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-radio-group v-model="form.status">
              <el-radio :value="1">正常</el-radio>
              <el-radio :value="0">禁用</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        
        <el-col :span="12">
          <el-form-item label="账户类型" prop="accountType">
            <el-select
              v-model="form.accountType"
              placeholder="请选择账户类型"
            >
              <el-option label="管理员" :value="1" />
              <el-option label="普通用户" :value="2" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="loading" @click="handleSubmit">
          确定
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import * as accountApi from '@/api/system/account'
import type { SysAccount } from '@/api/types/system'

defineOptions({ name: 'AccountForm' })

interface Props {
  visible: boolean
  formData: Partial<SysAccount>
  isEdit: boolean
}

interface Emits {
  (e: 'update:visible', value: boolean): void
  (e: 'success'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 表单引用
const formRef = ref<FormInstance>()
const loading = ref(false)

// 表单数据
const form = reactive<Partial<SysAccount>>({
  loginName: '',
  nickname: '',
  email: '',
  password: '',
  deptId: undefined,
  positionId: undefined,
  status: 1,
  accountType: 2
})

// 选项数据
const deptOptions = ref<any[]>([])
const positionOptions = ref<any[]>([])

// 表单验证规则
const rules: FormRules = {
  loginName: [
    { required: true, message: '请输入登录名', trigger: 'blur' },
    { min: 3, max: 20, message: '登录名长度为3-20个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '登录名只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度为2-20个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为6-20个字符', trigger: 'blur' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ],
  accountType: [
    { required: true, message: '请选择账户类型', trigger: 'change' }
  ]
}

/**
 * 关闭对话框
 */
const handleClose = () => {
  emit('update:visible', false)
  resetForm()
}

/**
 * 重置表单
 */
const resetForm = () => {
  formRef.value?.resetFields()
  Object.assign(form, {
    loginName: '',
    nickname: '',
    email: '',
    password: '',
    deptId: undefined,
    positionId: undefined,
    status: 1,
    accountType: 2
  })
}

/**
 * 提交表单
 */
const handleSubmit = async () => {
  if (!formRef.value) return
  
  try {
    await formRef.value.validate()
    loading.value = true
    
    if (props.isEdit) {
      await accountApi.updateAccount(form as SysAccount)
      ElMessage.success('更新成功')
    } else {
      await accountApi.createAccount(form as SysAccount)
      ElMessage.success('创建成功')
    }
    
    emit('success')
  } catch (error) {
    console.error('提交失败：', error)
  } finally {
    loading.value = false
  }
}

/**
 * 获取部门选项
 */
const getDeptOptions = async () => {
  try {
    // TODO: 调用部门API获取部门树
    deptOptions.value = []
  } catch (error) {
    console.error('获取部门列表失败：', error)
  }
}

/**
 * 获取职位选项
 */
const getPositionOptions = async () => {
  try {
    // TODO: 调用职位API获取职位列表
    positionOptions.value = []
  } catch (error) {
    console.error('获取职位列表失败：', error)
  }
}

// 监听表单数据变化
watch(
  () => props.formData,
  (newData) => {
    if (newData && Object.keys(newData).length > 0) {
      Object.assign(form, newData)
    }
  },
  { deep: true, immediate: true }
)

// 监听编辑状态变化，动态调整密码验证规则
watch(
  () => props.isEdit,
  (isEdit) => {
    if (isEdit) {
      // 编辑模式下移除密码必填验证
      delete rules.password
    } else {
      // 新增模式下添加密码必填验证
      rules.password = [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, max: 20, message: '密码长度为6-20个字符', trigger: 'blur' }
      ]
    }
  }
)

// 初始化
onMounted(() => {
  getDeptOptions()
  getPositionOptions()
})
</script>

<style scoped>
.dialog-footer {
  text-align: right;
}
</style>