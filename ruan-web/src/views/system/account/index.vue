<!--
  系统账户管理页面
  提供账户的增删改查、角色分配等功能
-->
<template>
  <div class="account-management">
    <!-- 搜索区域 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="queryParams" :inline="true" class="search-form">
        <el-form-item label="登录名">
          <el-input
            v-model="queryParams.loginName"
            placeholder="请输入登录名"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="昵称">
          <el-input
            v-model="queryParams.nickname"
            placeholder="请输入昵称"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="邮箱">
          <el-input
            v-model="queryParams.email"
            placeholder="请输入邮箱"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="状态">
          <el-select
            v-model="queryParams.status"
            placeholder="请选择状态"
            clearable
            style="width: 120px"
          >
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetQuery">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 操作区域 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span class="card-title">账户列表</span>
          <div class="card-actions">
            <el-button
              type="primary"
              @click="handleAdd"
              v-if="hasPermission('system:account:add')"
            >
              <el-icon><Plus /></el-icon>
              新增账户
            </el-button>
            <el-button
              type="danger"
              :disabled="!multipleSelection.length"
              @click="handleBatchDelete"
              v-if="hasPermission('system:account:delete')"
            >
              <el-icon><Delete /></el-icon>
              批量删除
            </el-button>
          </div>
        </div>
      </template>

      <!-- 数据表格 -->
      <el-table
        v-loading="loading"
        :data="tableData"
        @selection-change="handleSelectionChange"
        stripe
        border
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="loginName" label="登录名" min-width="120" />
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column prop="deptName" label="部门" min-width="120" />
        <el-table-column prop="positionName" label="职位" min-width="120" />
        
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="createTime" label="创建时间" width="160" align="center" />
        
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              @click="handleEdit(row)"
              v-if="hasPermission('system:account:edit')"
            >
              编辑
            </el-button>
            <el-button
              type="warning"
              size="small"
              @click="handleAssignRoles(row)"
              v-if="hasPermission('system:account:role')"
            >
              分配角色
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
              v-if="hasPermission('system:account:delete')"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页组件 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleQuery"
          @current-change="handleQuery"
        />
      </div>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <AccountForm
      v-model:visible="formVisible"
      :form-data="formData"
      :is-edit="isEdit"
      @success="handleFormSuccess"
    />

    <!-- 角色分配对话框 -->
    <RoleAssign
      v-model:visible="roleVisible"
      :account-id="currentAccountId"
      @success="handleRoleSuccess"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import * as accountApi from '@/api/system/account'
import type { SysAccount, AccountQueryParams } from '@/api/types/system'
import AccountForm from './components/AccountForm.vue'
import RoleAssign from './components/RoleAssign.vue'

defineOptions({ name: 'AccountManagement' })

const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const tableData = ref<SysAccount[]>([])
const total = ref(0)
const multipleSelection = ref<SysAccount[]>([])

// 表单相关
const formVisible = ref(false)
const roleVisible = ref(false)
const isEdit = ref(false)
const formData = ref<Partial<SysAccount>>({})
const currentAccountId = ref<number>(0)

// 查询参数
const queryParams = reactive<AccountQueryParams>({
  pageNum: 1,
  pageSize: 20,
  loginName: '',
  nickname: '',
  email: '',
  status: undefined,
  deptId: undefined
})

/**
 * 检查权限
 */
const hasPermission = (permission: string): boolean => {
  return userStore.hasPermission(permission)
}

/**
 * 获取表格数据
 */
const getTableData = async () => {
  try {
    loading.value = true
    const response = await accountApi.getAccountList(queryParams)
    tableData.value = response.data.records
    total.value = response.data.total
  } catch (error) {
    console.error('获取账户列表失败：', error)
  } finally {
    loading.value = false
  }
}

/**
 * 搜索
 */
const handleQuery = () => {
  queryParams.pageNum = 1
  getTableData()
}

/**
 * 重置搜索
 */
const resetQuery = () => {
  Object.assign(queryParams, {
    pageNum: 1,
    pageSize: 20,
    loginName: '',
    nickname: '',
    email: '',
    status: undefined,
    deptId: undefined
  })
  getTableData()
}

/**
 * 新增账户
 */
const handleAdd = () => {
  formData.value = {}
  isEdit.value = false
  formVisible.value = true
}

/**
 * 编辑账户
 */
const handleEdit = (row: SysAccount) => {
  formData.value = { ...row }
  isEdit.value = true
  formVisible.value = true
}

/**
 * 删除账户
 */
const handleDelete = async (row: SysAccount) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除账户"${row.nickname}"吗？`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await accountApi.deleteAccount(row.id!)
    ElMessage.success('删除成功')
    getTableData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除账户失败：', error)
    }
  }
}

/**
 * 批量删除
 */
const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要删除选中的${multipleSelection.value.length}个账户吗？`,
      '批量删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const ids = multipleSelection.value.map(item => item.id!)
    await accountApi.batchDeleteAccount(ids)
    ElMessage.success('删除成功')
    getTableData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败：', error)
    }
  }
}

/**
 * 分配角色
 */
const handleAssignRoles = (row: SysAccount) => {
  currentAccountId.value = row.id!
  roleVisible.value = true
}

/**
 * 表格选择变化
 */
const handleSelectionChange = (selection: SysAccount[]) => {
  multipleSelection.value = selection
}

/**
 * 表单提交成功
 */
const handleFormSuccess = () => {
  formVisible.value = false
  getTableData()
}

/**
 * 角色分配成功
 */
const handleRoleSuccess = () => {
  roleVisible.value = false
  getTableData()
}

// 初始化
onMounted(() => {
  getTableData()
})
</script>

<style scoped>
.account-management {
  padding: 1rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.search-card {
  margin-bottom: 1rem;
}

.search-form {
  margin-bottom: 0;
}

.table-card {
  min-height: 0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 1.125rem;
  font-weight: 500;
  color: #1f2937;
}

.card-actions {
  display: flex;
  gap: 0.5rem;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 1rem;
}
</style>