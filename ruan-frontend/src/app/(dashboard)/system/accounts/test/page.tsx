import { AccountListTestPage } from '@/modules/system/components/account/AccountListTestPage'

/**
 * 账户管理无缓存测试页面
 * 用于测试无缓存查询功能
 * 
 * 测试方法：
 * 1. 访问 /system/accounts/test
 * 2. 打开浏览器开发者工具的Network面板
 * 3. 点击"刷新数据"按钮，观察是否发送新的API请求
 * 4. 点击"切换查询参数"按钮，观察是否发送新的API请求
 * 5. 检查控制台日志
 */
export default function AccountTestPage() {
  return <AccountListTestPage />
}