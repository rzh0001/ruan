'use client'

import { useState, useEffect, useMemo } from 'react'
import { useParams } from 'next/navigation'
import Image from 'next/image'
import { publicShareApi } from '@/modules/file/file.api'
import type { ShareFileVO } from '@/modules/file/file.types'
import { formatDateOnly } from '@/modules/commons/utils/date-utils'
import { Button } from '@/components/ui/button'
import { PasswordInput } from '@/components/ui/password-input'
import {
  Download, File, Image as ImageIcon, FileText, Loader2, AlertCircle,
  Lock, Globe, Clock, ArrowDownToLine, Video, Music, FileCode,
} from 'lucide-react'

/** 判断接口业务错误是否为「密码错误」（后端 BusinessException("密码错误")） */
export function isPasswordError(message: string): boolean {
  return message.includes('密码错误')
}

/** 初始 /info 加载失败（分享不存在/已过期等）的提示文案 */
export function shareErrorMessage(message: string): string {
  if (message.includes('过期')) return '分享已过期'
  return '文件不存在或分享已失效'
}

const MAX_TEXT_PREVIEW_SIZE = 5 * 1024 * 1024 // 5MB

/** 可预览的文本类 MIME 集合 */
const TEXT_MIMES = new Set([
  'application/json',
  'application/javascript',
  'application/typescript',
  'application/xml',
  'application/x-yaml',
  'application/x-sh',
  'application/x-javascript',
])

export default function SharePreviewPage() {
  const params = useParams()
  const shareCode = params.shareCode as string

  const [fileInfo, setFileInfo] = useState<ShareFileVO | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [password, setPassword] = useState('')
  const [verified, setVerified] = useState(false)
  const [verifyError, setVerifyError] = useState<string | null>(null)
  const [verifying, setVerifying] = useState(false)
  const [textContent, setTextContent] = useState<string | null>(null)
  const [textLoading, setTextLoading] = useState(false)
  const [loadedShareCode, setLoadedShareCode] = useState<string | null>(null)

  if (loadedShareCode !== shareCode) {
    // 分享码（路由参数）变化时同步重置状态，避免渲染上一个分享的残留内容。
    setLoadedShareCode(shareCode)
    setLoading(true)
    setError(null)
    setVerified(false)
    setFileInfo(null)
    setTextContent(null)
  }

  useEffect(() => {
    if (!shareCode) return

    // 密码分享未带密码时后端返回 200 + needPassword=true + 元信息（不含文件内容/下载地址），
    // 前端据此渲染密码输入框；而不是被 400「密码错误」打进 catch 变成「分享已失效」。
    publicShareApi.getInfo(shareCode)
      .then(res => {
        setFileInfo(res.data)
        // 公开分享直接可预览（shareType==null 旧数据/缺省也按公开处理）；
        // 密码分享需要用户输入密码后通过 /info?password=... 校验。
        if (res.data.shareType === 1 || res.data.shareType == null) {
          setVerified(true)
        }
      })
      .catch((err: unknown) => {
        const msg = err instanceof Error ? err.message : ''
        setError(shareErrorMessage(msg))
      })
      .finally(() => setLoading(false))
  }, [shareCode])

  /** 密码验证 */
  const handleVerify = async () => {
    if (!password.trim()) return
    setVerifying(true)
    setVerifyError(null)

    try {
      // 调用 info 接口并带密码验证；通过后返回完整信息（needPassword=false）
      const res = await publicShareApi.getInfo(shareCode, password.trim())
      setFileInfo(res.data)
      if (res.data.needPassword === true) {
        setVerifyError('密码错误，请重试')
        return
      }
      setVerified(true)
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : ''
      if (isPasswordError(msg)) {
        setVerifyError('密码错误，请重试')
      } else {
        // 过期/失效等非密码错误：给出后端真实提示（保留密码框，避免死路）
        setVerifyError(msg || '验证失败，请重试')
      }
    } finally {
      setVerifying(false)
    }
  }

  const mime = fileInfo?.mimeType ?? ''
  const isImage = mime.startsWith('image/')
  const isPdf = mime === 'application/pdf'
  const isVideo = mime.startsWith('video/')
  const isAudio = mime.startsWith('audio/')
  const isText = mime.startsWith('text/') || TEXT_MIMES.has(mime)
  const previewSupported = isImage || isPdf || isVideo || isAudio || isText
  const needsPassword = fileInfo?.shareType === 2 && !verified

  const pwParam = useMemo(() => {
    if (fileInfo?.shareType === 2 && verified && password.trim()) {
      return `?password=${encodeURIComponent(password.trim())}`
    }
    return ''
  }, [fileInfo?.shareType, verified, password])

  const previewUrl = `/api/public/file-share/share/${shareCode}/preview${pwParam}`
  const downloadUrl = `/api/public/file-share/share/${shareCode}/download${pwParam}`

  /** 文本文件预览：校验通过且体积合规的文本文件才需要 fetch（派生条件） */
  const shouldLoadText = Boolean(verified && fileInfo && isText && fileInfo.fileSize <= MAX_TEXT_PREVIEW_SIZE)

  const [textLoadKey, setTextLoadKey] = useState('')
  const currentTextLoadKey = shouldLoadText ? `${shareCode}:${fileInfo?.fileId ?? ''}` : ''
  if (textLoadKey !== currentTextLoadKey) {
    setTextLoadKey(currentTextLoadKey)
    setTextContent(null)
    setTextLoading(shouldLoadText)
  }
  useEffect(() => {
    if (!shouldLoadText) {
      return
    }

    const controller = new AbortController()
    fetch(previewUrl, { signal: controller.signal })
      .then(res => {
        if (!res.ok) throw new Error()
        return res.text()
      })
      .then(text => {
        if (!controller.signal.aborted) setTextContent(text)
      })
      .catch(() => {
        if (!controller.signal.aborted) setTextContent('（无法加载文件内容）')
      })
      .finally(() => {
        if (!controller.signal.aborted) setTextLoading(false)
      })
    return () => {
      // 路由/文件变化时中止旧请求，忽略过期响应
      controller.abort()
    }
  }, [shouldLoadText, previewUrl])

  const formatSize = (bytes: number) => {
    if (bytes < 1024) return `${bytes} B`
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
  }

  return (
    <div className="min-h-screen bg-gradient-to-b from-muted/30 to-background">
      {/* 简易顶栏 */}
      <header className="border-b bg-background/80 backdrop-blur-sm">
        <div className="max-w-4xl mx-auto px-4 h-14 flex items-center gap-2">
          <File className="h-5 w-5 text-primary" />
          <span className="font-semibold">文件分享</span>
        </div>
      </header>

      <main className="max-w-3xl mx-auto px-4 py-8">
        {loading && (
          <div className="flex flex-col items-center justify-center py-24 gap-3">
            <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
            <p className="text-muted-foreground text-sm">加载中...</p>
          </div>
        )}

        {error && !loading && (
          <div className="flex flex-col items-center justify-center py-24 gap-4">
            <AlertCircle className="h-12 w-12 text-destructive/60" />
            <p className="text-destructive font-medium">{error}</p>
            <p className="text-sm text-muted-foreground">分享链接可能已过期或已撤销</p>
          </div>
        )}

        {fileInfo && !loading && (
          <div className="space-y-6">
            {/* 文件信息卡片 */}
            <div className="bg-card border rounded-(--radius-ui-card) p-6 shadow-sm">
              <div className="flex items-start gap-4">
                <div className="p-3 bg-primary/10 rounded-(--radius-ui-card) shrink-0">
                  {isImage ? (
                    <ImageIcon className="h-8 w-8 text-primary" />
                  ) : isPdf ? (
                    <FileText className="h-8 w-8 text-red-500" />
                  ) : isVideo ? (
                    <Video className="h-8 w-8 text-blue-500" />
                  ) : isAudio ? (
                    <Music className="h-8 w-8 text-purple-500" />
                  ) : isText ? (
                    <FileCode className="h-8 w-8 text-amber-500" />
                  ) : (
                    <File className="h-8 w-8 text-muted-foreground" />
                  )}
                </div>
                <div className="flex-1 min-w-0">
                  <h1 className="text-lg font-semibold truncate">{fileInfo.fileName}</h1>
                  <div className="flex items-center gap-3 mt-1 text-sm text-muted-foreground">
                    <span>{formatSize(fileInfo.fileSize)}</span>
                    <span>·</span>
                    <span>{fileInfo.extension?.toUpperCase() || '未知'}</span>
                  </div>
                  {/* 分享信息 */}
                  <div className="flex flex-wrap items-center gap-3 mt-2 text-xs text-muted-foreground">
                    {fileInfo.shareType === 1 ? (
                      <span className="flex items-center gap-1"><Globe className="h-3 w-3 text-green-500" />公开分享</span>
                    ) : (
                      <span className="flex items-center gap-1"><Lock className="h-3 w-3 text-yellow-500" />密码保护</span>
                    )}
                    {fileInfo.sharerNickname && (
                      <span className="flex items-center gap-1">分享人：{fileInfo.sharerNickname}</span>
                    )}
                    {fileInfo.expireAt && (
                      <span className="flex items-center gap-1"><Clock className="h-3 w-3" />{formatDateOnly(fileInfo.expireAt)} 过期</span>
                    )}
                    {fileInfo.downloadLimit > 0 && (
                      <span className="flex items-center gap-1"><ArrowDownToLine className="h-3 w-3" />下载 {fileInfo.downloadCount}/{fileInfo.downloadLimit} 次</span>
                    )}
                  </div>
                  {fileInfo.remark && (
                    <div className="mt-2 text-xs text-muted-foreground/80 bg-muted/40 px-2.5 py-1.5 rounded-(--radius-ui-btn)">
                      📝 {fileInfo.remark}
                    </div>
                  )}
                </div>
                <a href={downloadUrl} download={!needsPassword}>
                  <Button className="shrink-0 gap-2" disabled={needsPassword}>
                    <Download className="h-4 w-4" />
                    下载文件
                  </Button>
                </a>
              </div>
            </div>

            {/* 密码验证 */}
            {needsPassword && (
              <div className="bg-card border rounded-(--radius-ui-card) p-6 shadow-sm">
                <div className="flex flex-col gap-3">
                  <label className="text-sm font-medium flex items-center gap-2">
                    <Lock className="h-4 w-4 text-yellow-500" />
                    此文件受密码保护，请输入访问密码
                  </label>
                  <div className="flex gap-2">
                    <div className="relative max-w-xs flex-1">
                      <PasswordInput
                        placeholder="请输入访问密码"
                        value={password}
                        onChange={e => { setPassword(e.target.value); setVerifyError(null) }}
                        onKeyDown={e => { if (e.key === 'Enter') handleVerify() }}
                      />
                    </div>
                    <Button onClick={handleVerify} disabled={!password.trim() || verifying}>
                      {verifying ? '验证中...' : '验证'}
                    </Button>
                  </div>
                  {verifyError && (
                    <p className="text-xs text-destructive">{verifyError}</p>
                  )}
                </div>
              </div>
            )}

            {/* 预览区域 */}
            {verified && previewSupported && (
              <div className="bg-card border rounded-(--radius-ui-card) p-2 shadow-sm">
                {isImage && (
                  <div className="flex items-center justify-center p-4 bg-muted/20 rounded-(--radius-ui-card) min-h-[300px]">
                    <Image
                      src={previewUrl}
                      alt={fileInfo.fileName}
                      width={1200}
                      height={800}
                      unoptimized
                      className="max-w-full max-h-[65vh] w-auto h-auto object-contain rounded-(--radius-ui-card)"
                    />
                  </div>
                )}
                {isPdf && (
                  <iframe
                    src={previewUrl}
                    className="w-full h-[70vh] rounded-(--radius-ui-card)"
                    title={fileInfo.fileName}
                  />
                )}
                {isVideo && (
                  <div className="flex items-center justify-center bg-muted/20 rounded-(--radius-ui-card) min-h-[200px]">
                    <video
                      controls
                      className="max-w-full max-h-[70vh] rounded-(--radius-ui-card)"
                      style={{ maxWidth: '100%' }}
                    >
                      <source src={previewUrl} type={mime} />
                      您的浏览器不支持视频播放
                    </video>
                  </div>
                )}
                {isAudio && (
                  <div className="flex flex-col items-center justify-center p-8 bg-muted/20 rounded-(--radius-ui-card) gap-4">
                    <Music className="h-12 w-12 text-muted-foreground/60" />
                    <audio
                      controls
                      className="w-full max-w-md"
                    >
                      <source src={previewUrl} type={mime} />
                      您的浏览器不支持音频播放
                    </audio>
                  </div>
                )}
                {isText && (
                  <div className="bg-muted/20 rounded-(--radius-ui-card) overflow-auto max-h-[70vh]">
                    {fileInfo.fileSize > MAX_TEXT_PREVIEW_SIZE ? (
                      <div className="flex flex-col items-center justify-center py-12 text-muted-foreground gap-3">
                        <FileCode className="h-12 w-12 opacity-40" />
                        <p className="text-sm">文件过大，无法在线预览</p>
                        <p className="text-xs">文件超过 5MB，请下载后查看</p>
                      </div>
                    ) : textLoading ? (
                      <div className="flex items-center justify-center py-12">
                        <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
                      </div>
                    ) : (
                      <pre className="p-4 text-sm font-mono whitespace-pre-wrap break-all">
                        <code>{textContent}</code>
                      </pre>
                    )}
                  </div>
                )}
              </div>
            )}

            {/* 不支持的预览类型 */}
            {verified && !previewSupported && (
              <div className="bg-card border rounded-(--radius-ui-card) p-8 shadow-sm">
                <div className="flex flex-col items-center gap-3 text-muted-foreground">
                  <File className="h-12 w-12 opacity-40" />
                  <p>该文件类型不支持在线预览</p>
                  <p className="text-sm">请点击上方按钮下载文件</p>
                </div>
              </div>
            )}
          </div>
        )}
      </main>
    </div>
  )
}
