import { useCallback, useEffect, useRef, useState } from 'react'
import { toast } from 'sonner'

import { runtimeLogApi, type RuntimeLogResult } from './runtimeLog.data'

const POLL_INTERVAL_MS = 2500
const LINE_LIMIT = 200

/** 判断是否产生可追加的新日志；请求乱序时由调用方先按 generation 丢弃响应。 */
export function hasIncrementalUpdate(
  content: string,
  nextOffset: number,
  hasMore: boolean,
  previousOffset: number,
): boolean {
  return content.length > 0 || nextOffset > previousOffset || hasMore;
}


export interface RuntimeLogStreamOptions {
  fileName: string
  keyword: string
  jobName: string
  traceId?: string
  realtime: boolean
}

/** 运行日志流：历史加载完成后再启动轮询，过期响应一律丢弃。 */
export function useRuntimeLogStream(options: RuntimeLogStreamOptions) {
  const { fileName, keyword, jobName, traceId, realtime } = options
  const [content, setContent] = useState('')
  const [loading, setLoading] = useState(false)
  const [running, setRunning] = useState(false)
  const offsetRef = useRef<number | null>(null)
  const generationRef = useRef(0)
  const requestSeqRef = useRef(0)

  const resetStream = useCallback(() => {
    generationRef.current += 1
    requestSeqRef.current = 0
    offsetRef.current = null
    setContent('')
  }, [])

  const loadHistory = useCallback(async () => {
    if (!fileName) return
    const generation = generationRef.current
    const requestId = ++requestSeqRef.current
    setLoading(true)
    try {
      const result: RuntimeLogResult = await runtimeLogApi.read({
        fileName,
        keyword: keyword || undefined,
        jobName: jobName || undefined,
        traceId: traceId || undefined,
        lineLimit: LINE_LIMIT,
      })
      if (generation !== generationRef.current || requestId !== requestSeqRef.current) return
      setContent(result.content)
      offsetRef.current = result.nextOffset
    } catch (error) {
      if (generation !== generationRef.current || requestId !== requestSeqRef.current) return
      toast.error(error instanceof Error ? error.message : '读取运行日志失败')
    } finally {
      if (generation === generationRef.current && requestId === requestSeqRef.current) setLoading(false)
    }
  }, [fileName, keyword, jobName, traceId])

  const poll = useCallback(async () => {
    if (!fileName || running || offsetRef.current == null) return
    const generation = generationRef.current
    const requestId = ++requestSeqRef.current
    const requestOffset = offsetRef.current
    setRunning(true)
    try {
      const result = await runtimeLogApi.read({
        fileName,
        keyword: keyword || undefined,
        jobName: jobName || undefined,
        traceId: traceId || undefined,
        lineLimit: LINE_LIMIT,
        offset: requestOffset,
      })
      if (generation !== generationRef.current || requestId !== requestSeqRef.current) return
      const hasNewContent = hasIncrementalUpdate(
        result.content,
        result.nextOffset,
        result.hasMore,
        requestOffset,
      )
      if (hasNewContent) {
        offsetRef.current = result.nextOffset
        if (result.content) setContent((previous) => (previous ? `${previous}\n${result.content}` : result.content))
      }
    } catch (error) {
      if (generation !== generationRef.current || requestId !== requestSeqRef.current) return
      toast.error(error instanceof Error ? error.message : '读取运行日志失败')
    } finally {
      if (generation === generationRef.current && requestId === requestSeqRef.current) setRunning(false)
    }
  }, [fileName, keyword, jobName, traceId, running])

  useEffect(() => {
    if (!realtime || !fileName) return
    const timer = window.setTimeout(() => {
      void loadHistory()
    }, 0)
    return () => window.clearTimeout(timer)
  }, [realtime, fileName, keyword, jobName, traceId, loadHistory])

  useEffect(() => {
    if (!realtime || !fileName || loading) return
    const timer = window.setInterval(() => {
      void poll()
    }, POLL_INTERVAL_MS)
    return () => window.clearInterval(timer)
  }, [realtime, fileName, offsetRef, loading, poll])

  return { content, loading, running, resetStream, loadHistory, poll }
}
