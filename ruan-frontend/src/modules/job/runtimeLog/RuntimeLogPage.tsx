'use client'

import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Pause, Play, RotateCcw } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Switch } from '@/components/ui/switch'

import { useRuntimeLogFiles } from './runtimeLog.data'
import { useRuntimeLogStream } from './useRuntimeLogStream'

export interface RuntimeLogPageProps {
  /** 从任务日志“查看运行日志”入口带入的 traceId；作为过滤条件立即加载。 */
  initialTraceId?: string
}

/** 运行日志查看页：历史模式读全量尾部，实时模式轮询活动文件增量。 */
export function RuntimeLogPage({ initialTraceId }: RuntimeLogPageProps = {}) {
  return <RuntimeLogContent initialTraceId={initialTraceId} />
}

function RuntimeLogContent({ initialTraceId }: RuntimeLogPageProps) {
  const { data: files = [], isLoading: filesLoading } = useRuntimeLogFiles()
  const [fileName, setFileName] = useState<string>('')
  const [realtime, setRealtime] = useState(false)
  const [following, setFollowing] = useState(true)
  const [keyword, setKeyword] = useState('')
  const [jobName, setJobName] = useState('')
  const [traceId, setTraceId] = useState(initialTraceId ?? '')
  const preRef = useRef<HTMLPreElement>(null)

  const selectedFile = useMemo(
    () => fileName || files.find((item) => item.active)?.fileName || files[0]?.fileName || '',
    [fileName, files],
  )
  const selectedIsArchive = selectedFile.endsWith('.gz') || selectedFile.endsWith('.zip')
  const realtimeEnabled = realtime && !selectedIsArchive
  const stream = useRuntimeLogStream({
    fileName: selectedFile,
    keyword,
    jobName,
    traceId,
    realtime: realtimeEnabled,
  })

  const scrollToBottom = useCallback(() => {
    if (!following) return
    requestAnimationFrame(() => {
      if (preRef.current) preRef.current.scrollTop = preRef.current.scrollHeight
    })
  }, [following])

  useEffect(() => {
    scrollToBottom()
  }, [stream.content, scrollToBottom])

  const handleSearch = () => {
    stream.resetStream()
    void stream.loadHistory()
  }

  // 从任务日志带 traceId 进入时，文件列表就绪后自动加载一次，避免用户再手点“加载日志”。
  const autoLoadRef = useRef(false)
  useEffect(() => {
    if (autoLoadRef.current || !initialTraceId || !selectedFile || stream.loading) return
    autoLoadRef.current = true
    const timer = window.setTimeout(() => {
      void stream.loadHistory()
    }, 0)
    return () => window.clearTimeout(timer)
  }, [initialTraceId, selectedFile, stream])

  const handleClear = () => {
    stream.resetStream()
  }

  return (
    <div className="h-full flex flex-col">
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">运行日志</h1>
          <p className="text-xs text-muted-foreground">查看后台日志文件，支持历史归档与实时增量</p>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-sm text-muted-foreground">实时模式</span>
          <Switch
            checked={realtimeEnabled}
            onCheckedChange={setRealtime}
            disabled={selectedIsArchive}
            aria-label="实时模式"
          />
          {selectedIsArchive ? (
            <span className="text-xs text-muted-foreground">归档文件不支持实时模式</span>
          ) : null}
          {realtimeEnabled && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => setFollowing((value) => !value)}
            >
              {following ? <Pause className="h-4 w-4 mr-1" /> : <Play className="h-4 w-4 mr-1" />}
              {following ? '暂停跟随' : '继续跟随'}
            </Button>
          )}
          <Button variant="outline" size="sm" onClick={handleClear}>
            <RotateCcw className="h-4 w-4 mr-1" />清空显示
          </Button>
        </div>
      </div>

      <div className="flex-1 min-h-0 flex flex-col py-2 px-4 gap-2">
        <div className="flex flex-wrap items-end gap-2">
          <div className="flex flex-col gap-1 min-w-[240px]">
            <Label htmlFor="runtime-log-file">日志文件</Label>
            <Select value={selectedFile} onValueChange={setFileName}>
              <SelectTrigger id="runtime-log-file">
                <SelectValue placeholder={filesLoading ? '加载中...' : '选择日志文件'} />
              </SelectTrigger>
              <SelectContent>
                {files.map((item) => (
                  <SelectItem key={item.fileName} value={item.fileName}>
                    {item.fileName}{item.active ? '（活动）' : ''}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div className="flex flex-col gap-1 min-w-[180px]">
            <Label htmlFor="runtime-log-keyword">关键字</Label>
            <Input id="runtime-log-keyword" value={keyword} onChange={(event) => setKeyword(event.target.value)}
              placeholder="按日志内容过滤" onKeyDown={(event) => { if (event.key === 'Enter') handleSearch() }} />
          </div>
          <div className="flex flex-col gap-1 min-w-[180px]">
            <Label htmlFor="runtime-log-job">任务名</Label>
            <Input id="runtime-log-job" value={jobName} onChange={(event) => setJobName(event.target.value)}
              placeholder="按任务名过滤" onKeyDown={(event) => { if (event.key === 'Enter') handleSearch() }} />
          </div>
          <div className="flex flex-col gap-1 min-w-[240px]">
            <Label htmlFor="runtime-log-trace">traceId</Label>
            <Input id="runtime-log-trace" value={traceId} onChange={(event) => setTraceId(event.target.value)}
              placeholder="按 traceId 精确过滤" onKeyDown={(event) => { if (event.key === 'Enter') handleSearch() }} />
          </div>
          <Button onClick={handleSearch} disabled={stream.loading || !selectedFile}>加载日志</Button>
        </div>

        <div className="flex-1 min-h-0 rounded-(--radius-ui-card) border border-border bg-card">
          <pre
            ref={preRef}
            className="h-full overflow-auto p-3 text-xs leading-relaxed font-mono whitespace-pre-wrap break-all"
            aria-label="运行日志正文"
          >
            {stream.content || (filesLoading ? '加载日志文件列表...' : '暂无日志内容')}
          </pre>
        </div>
      </div>
    </div>
  )
}
