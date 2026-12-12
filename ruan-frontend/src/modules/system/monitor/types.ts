/** GET /api/system/monitor 返回的服务器运行指标（对应后端 ServerMonitorVO） */
export interface ServerMonitor {
  osName: string
  osArch: string
  osVersion: string
  javaVersion: string
  javaVendor: string
  cpuCores: number
  systemCpuLoad: number
  processCpuLoad: number
  jvmTotalMemoryMb: number
  jvmUsedMemoryMb: number
  jvmMaxMemoryMb: number
  jvmMemoryUsage: number
  systemTotalMemoryGb: number
  systemFreeMemoryGb: number
  systemMemoryUsage: number
  diskTotalGb: number
  diskFreeGb: number
  diskUsage: number
  startTime: string
  uptimeSeconds: number
}
