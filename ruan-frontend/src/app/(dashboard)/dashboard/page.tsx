import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { TabDemo } from '@/components/demo/TabDemo'
import { Users, Shield, Clock, TrendingUp } from 'lucide-react'

export default function DashboardPage() {
  const stats = [
    {
      title: '总用户数',
      value: '1,234',
      description: '较上月增长 12%',
      icon: Users,
      color: 'text-blue-600',
      bgColor: 'bg-blue-100',
    },
    {
      title: '活跃角色',
      value: '23',
      description: '系统角色总数',
      icon: Shield,
      color: 'text-green-600',
      bgColor: 'bg-green-100',
    },
    {
      title: '运行任务',
      value: '45',
      description: '定时任务执行中',
      icon: Clock,
      color: 'text-yellow-600',
      bgColor: 'bg-yellow-100',
    },
    {
      title: '币安账户',
      value: '8',
      description: '已连接账户',
      icon: TrendingUp,
      color: 'text-purple-600',
      bgColor: 'bg-purple-100',
    },
  ]

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold text-gray-900">仪表板</h1>
        <p className="text-gray-600">欢迎使用 Ruan 管理系统</p>
      </div>

      {/* 统计卡片 */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {stats.map((stat) => (
          <Card key={stat.title}>
            <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
              <CardTitle className="text-sm font-medium text-gray-600">
                {stat.title}
              </CardTitle>
              <div className={`p-2 rounded-full ${stat.bgColor}`}>
                <stat.icon className={`h-4 w-4 ${stat.color}`} />
              </div>
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-bold">{stat.value}</div>
              <p className="text-xs text-gray-600 mt-1">
                {stat.description}
              </p>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* 快速操作 */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <CardTitle>快速操作</CardTitle>
            <CardDescription>
              常用功能快速入口
            </CardDescription>
          </CardHeader>
          <CardContent>
            <div className="grid grid-cols-2 gap-4">
              <div className="p-4 border rounded-lg hover:bg-gray-50 cursor-pointer">
                <Users className="h-8 w-8 text-blue-600 mb-2" />
                <h3 className="font-medium">用户管理</h3>
                <p className="text-sm text-gray-600">管理系统用户</p>
              </div>
              <div className="p-4 border rounded-lg hover:bg-gray-50 cursor-pointer">
                <Shield className="h-8 w-8 text-green-600 mb-2" />
                <h3 className="font-medium">权限配置</h3>
                <p className="text-sm text-gray-600">配置用户权限</p>
              </div>
              <div className="p-4 border rounded-lg hover:bg-gray-50 cursor-pointer">
                <Clock className="h-8 w-8 text-yellow-600 mb-2" />
                <h3 className="font-medium">任务调度</h3>
                <p className="text-sm text-gray-600">管理定时任务</p>
              </div>
              <div className="p-4 border rounded-lg hover:bg-gray-50 cursor-pointer">
                <TrendingUp className="h-8 w-8 text-purple-600 mb-2" />
                <h3 className="font-medium">数据监控</h3>
                <p className="text-sm text-gray-600">查看系统数据</p>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>系统状态</CardTitle>
            <CardDescription>
              当前系统运行状态
            </CardDescription>
          </CardHeader>
          <CardContent>
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">系统状态</span>
                <span className="text-sm text-green-600 bg-green-100 px-2 py-1 rounded">
                  正常运行
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">数据库连接</span>
                <span className="text-sm text-green-600 bg-green-100 px-2 py-1 rounded">
                  已连接
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">缓存服务</span>
                <span className="text-sm text-green-600 bg-green-100 px-2 py-1 rounded">
                  正常
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">任务调度</span>
                <span className="text-sm text-green-600 bg-green-100 px-2 py-1 rounded">
                  运行中
                </span>
              </div>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* 多标签页功能演示 */}
      <TabDemo />
    </div>
  )
}