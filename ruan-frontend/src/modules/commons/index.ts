/**
 * Commons 模块统一导出
 * 包含通用组件、工具函数、类型定义等
 */

// 类型定义
export * from '@/types/api'
export * from '@/types/auth'

// API 相关
export * from '@/lib/auth'

// 组件
export * from '@/components/ActionButtons'
export * from '@/components/ActionMenu'
export * from '@/components/DetailActionButtons'
export * from '@/components/BatchActions'
export * from '@/components/ColumnControl'
export * from '@/components/DataTable'
export * from '@/components/DeleteConfirmDialog'
export * from '@/components/FilePicker'
export * from '@/components/FileUpload'
export * from '@/components/DictCodePicker'
export * from '@/components/DictLabel'
export * from '@/components/DictSelect'
export * from '@/components/IconPicker'
export * from '@/components/ImageUpload'
export * from '@/components/ImportDialog'
export * from '@/components/Loading'
export * from '@/components/LoginForm'
export * from '@/components/Pagination'
export * from '@/components/SearchForm'
export * from '@/components/StatusBadge'

// Hooks
export * from '@/hooks/useTableData'
export * from '@/hooks/useUrlSearchParams'
export * from '@/hooks/useTabSync'
export * from '@/hooks/useNavigationMenu'

// 工具函数
export * from '@/utils/import-export'
export * from '@/utils/icon-mapper'

// 状态管理
export * from '@/stores/auth'
export * from '@/stores/tabs'

// 提供者
export * from '@/components/Providers'