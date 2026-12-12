'use client'

import { useQuery } from '@tanstack/react-query'
import { Activity, Cpu, Database, HardDrive, MemoryStick, RefreshCw, Server } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { apiClient } from '@/lib/client'
import type { ServerMonitor } from './types'
import { formatDateTime, formatMemory, formatPercent, formatUptime } from './utils'

function MetricCard({
  title,
  value,
  hint,
  percent,
  icon: Icon,
}: {
  title: string
  value: string
  hint?: string
  percent?: number
  icon: typeof Cpu
}) {
  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
        <CardTitle className="text-sm font-medium text-muted-foreground">{title}</CardTitle>
        <Icon className="h-4 w-4 text-muted-foreground" />
      </CardHeader>
      <CardContent className="space-y-2">
        <div className="text-2xl font-bold">{value}</div>
        {hint ? <p className="text-xs text-muted-foreground">{hint}</p> : null}
        {percent === undefined ? null : (
          <Progress value={Math.min(100, Math.max(0, percent))} aria-label={`${title}使用率`} />
        )}
      </CardContent>
    </Card>
  )
}

export function MonitorPage() {
  const { data, error, isPending, isError, isFetching, refetch } = useQuery({
    queryKey: ['server-monitor'],
    queryFn: async () => {
      const response = await apiClient.get<ServerMonitor>('/api/system/monitor')
      return response.data
    },
    refetchInterval: 10000,
    staleTime: 5000,
  })

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-foreground">服务监控</h1>
          <p className="text-muted-foreground">CPU、内存与磁盘的实时运行状态（每 10 秒自动刷新）</p>
        </div>
        <Button variant="outline" onClick={() => void refetch()} disabled={isFetching}>
          <RefreshCw className={`mr-2 h-4 w-4 ${isFetching ? 'animate-spin' : ''}`} />
          刷新
        </Button>
      </div>

      {isPending ? <p className="text-sm text-muted-foreground">正在获取服务器状态…</p> : null}
      {isError ? (
        <Card>
          <CardContent className="pt-6 text-sm text-destructive">
            获取服务器状态失败：{error instanceof Error ? error.message : '未知错误'}
            （该接口仅管理员可访问）
          </CardContent>
        </Card>
      ) : null}

      {data ? (
        <>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-4">
            <MetricCard
              title="系统 CPU"
              value={formatPercent(data.systemCpuLoad)}
              hint={`进程 CPU ${formatPercent(data.processCpuLoad)}`}
              percent={data.systemCpuLoad}
              icon={Cpu}
            />
            <MetricCard
              title="JVM 内存"
              value={formatMemory(data.jvmUsedMemoryMb)}
              hint={`已提交 ${formatMemory(data.jvmTotalMemoryMb)} / 上限 ${formatMemory(data.jvmMaxMemoryMb)}`}
              percent={data.jvmMemoryUsage}
              icon={MemoryStick}
            />
            <MetricCard
              title="系统内存"
              value={formatPercent(data.systemMemoryUsage)}
              hint={`空闲 ${data.systemFreeMemoryGb.toFixed(1)} / 共 ${data.systemTotalMemoryGb.toFixed(1)} GB`}
              percent={data.systemMemoryUsage}
              icon={Activity}
            />
            <MetricCard
              title="磁盘空间"
              value={formatPercent(data.diskUsage)}
              hint={`可用 ${data.diskFreeGb.toFixed(1)} / 共 ${data.diskTotalGb.toFixed(1)} GB`}
              percent={data.diskUsage}
              icon={HardDrive}
            />
          </div>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <Server className="h-4 w-4" /> 运行环境
                </CardTitle>
                <CardDescription>操作系统与 JVM 信息</CardDescription>
              </CardHeader>
              <CardContent>
                <dl className="space-y-2 text-sm">
                  {[
                    ['操作系统', `${data.osName} ${data.osVersion}`],
                    ['系统架构', data.osArch],
                    ['Java', `${data.javaVendor} ${data.javaVersion}`],
                    ['CPU 核心', String(data.cpuCores)],
                  ].map(([label, value]) => (
                    <div key={label} className="flex justify-between gap-4">
                      <dt className="text-muted-foreground">{label}</dt>
                      <dd className="text-right font-medium">{value}</dd>
                    </div>
                  ))}
                </dl>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <Database className="h-4 w-4" /> 运行时长
                </CardTitle>
                <CardDescription>服务启动时间与持续运行时间</CardDescription>
              </CardHeader>
              <CardContent>
                <dl className="space-y-2 text-sm">
                  {[
                    ['启动时间', formatDateTime(data.startTime)],
                    ['运行时长', formatUptime(data.uptimeSeconds)],
                  ].map(([label, value]) => (
                    <div key={label} className="flex justify-between gap-4">
                      <dt className="text-muted-foreground">{label}</dt>
                      <dd className="text-right font-medium">{value}</dd>
                    </div>
                  ))}
                </dl>
              </CardContent>
            </Card>
          </div>
        </>
      ) : null}
    </div>
  )
}
