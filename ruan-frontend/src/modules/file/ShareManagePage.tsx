'use client'

import { useState } from 'react'
import { toast } from 'sonner'
import {
  Trash2, Link2, Globe, Lock, Copy, Check, ExternalLink, File,
  Image, FileText, FileSpreadsheet, FileArchive, FileCode, Video, Music,
  Calendar, Download, Clock, ShieldCheck, ShieldAlert, AlertCircle,
} from 'lucide-react'
import { formatDateOnly } from '@/modules/commons/utils/date-utils'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { useShareList, useRevokeShare } from './file.hooks'
import type { ShareListVO } from './file.types'

const formatSize = (bytes: number) => {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

const getFileMeta = (share: ShareListVO) => {
  const ext = (share.extension || '').toLowerCase()
  const mime = share.mimeType || ''
  const imageExts = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg', 'ico']
  const docExts = ['doc', 'docx']
  const sheetExts = ['xls', 'xlsx', 'csv']
  const pptExts = ['ppt', 'pptx']
  const archiveExts = ['zip', 'rar', '7z', 'tar', 'gz']
  const codeExts = ['js', 'ts', 'jsx', 'tsx', 'java', 'py', 'go', 'rs', 'c', 'cpp', 'h', 'html', 'css', 'json', 'xml', 'yaml', 'sql', 'md']

  if (imageExts.includes(ext) || mime.startsWith('image/')) {
    return { icon: Image, color: 'text-blue-500', bg: 'bg-blue-50', stripe: 'from-blue-400 to-blue-600' }
  }
  if (ext === 'pdf') {
    return { icon: FileText, color: 'text-red-500', bg: 'bg-red-50', stripe: 'from-red-400 to-red-600' }
  }
  if (docExts.includes(ext)) {
    return { icon: FileText, color: 'text-indigo-500', bg: 'bg-indigo-50', stripe: 'from-indigo-400 to-indigo-600' }
  }
  if (sheetExts.includes(ext)) {
    return { icon: FileSpreadsheet, color: 'text-green-500', bg: 'bg-green-50', stripe: 'from-green-400 to-green-600' }
  }
  if (pptExts.includes(ext)) {
    return { icon: FileText, color: 'text-orange-500', bg: 'bg-orange-50', stripe: 'from-orange-400 to-orange-600' }
  }
  if (archiveExts.includes(ext)) {
    return { icon: FileArchive, color: 'text-yellow-500', bg: 'bg-yellow-50', stripe: 'from-yellow-400 to-yellow-600' }
  }
  if (mime.startsWith('video/')) {
    return { icon: Video, color: 'text-pink-500', bg: 'bg-pink-50', stripe: 'from-pink-400 to-pink-600' }
  }
  if (mime.startsWith('audio/')) {
    return { icon: Music, color: 'text-violet-500', bg: 'bg-violet-50', stripe: 'from-violet-400 to-violet-600' }
  }
  if (codeExts.includes(ext) || mime.startsWith('text/')) {
    return { icon: FileCode, color: 'text-slate-600', bg: 'bg-slate-100', stripe: 'from-slate-400 to-slate-600' }
  }
  return { icon: File, color: 'text-muted-foreground', bg: 'bg-muted', stripe: 'from-muted-foreground to-muted' }
}

const ShareTypeBadge = ({ shareType }: { shareType: number }) => {
  if (shareType === 1) {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-green-50 px-2 py-0.5 text-xs font-medium text-green-600 dark:bg-green-950/30 dark:text-green-400">
        <Globe className="h-3 w-3" />
        公开分享
      </span>
    )
  }
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2 py-0.5 text-xs font-medium text-amber-600 dark:bg-amber-950/30 dark:text-amber-400">
      <Lock className="h-3 w-3" />
      密码访问
    </span>
  )
}

const StatusBadge = ({ status }: { status: number }) => {
  if (status === 1) {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-primary/10 px-2 py-0.5 text-xs font-medium text-primary">
        <ShieldCheck className="h-3 w-3" />
        有效
      </span>
    )
  }
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-muted px-2 py-0.5 text-xs font-medium text-muted-foreground">
      <ShieldAlert className="h-3 w-3" />
      已撤销
    </span>
  )
}

export function ShareManagePage() {
  const [pageNum, setPageNum] = useState(1)
  const [copyIndex, setCopyIndex] = useState<number | null>(null)
  const revokeShare = useRevokeShare()

  const { data: pageData, isLoading } = useShareList({ pageNum, pageSize: 20 })
  const shares = pageData?.data?.records ?? []

  const handleRevoke = async (shareId: string) => {
    try {
      await revokeShare.mutateAsync(shareId)
      toast.success('分享已撤销')
    } catch {
      toast.error('撤销失败')
    }
  }

  const copyLink = async (shareCode: string, index: number) => {
    const link = `${window.location.origin}/share/${shareCode}`
    try {
      await navigator.clipboard.writeText(link)
      setCopyIndex(index)
      setTimeout(() => setCopyIndex(null), 2000)
      toast.success('链接已复制')
    } catch {
      toast.error('复制失败')
    }
  }

  const openLink = (shareCode: string) => {
    window.open(`${window.location.origin}/share/${shareCode}`, '_blank', 'noopener,noreferrer')
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">我的分享</h1>
          <p className="text-sm text-muted-foreground mt-0.5">
            共 {pageData?.data?.totalRow ?? shares.length} 条分享链接
          </p>
        </div>
      </div>

      {isLoading && shares.length === 0 && (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {Array.from({ length: 6 }).map((_, i) => (
            <Card key={i} className="overflow-hidden">
              <div className="h-1.5 bg-muted animate-pulse" />
              <CardContent className="p-5 space-y-4">
                <div className="flex items-start gap-4">
                  <div className="h-12 w-12 rounded-(--radius-ui-card) bg-muted animate-pulse" />
                  <div className="flex-1 space-y-2 pt-1">
                    <div className="h-4 w-3/4 rounded-(--radius-ui-sm) bg-muted animate-pulse" />
                    <div className="h-3 w-1/3 rounded-(--radius-ui-sm) bg-muted animate-pulse" />
                  </div>
                </div>
                <div className="h-8 rounded-(--radius-ui-card) bg-muted animate-pulse" />
                <div className="flex gap-2">
                  <div className="h-3 w-16 rounded-(--radius-ui-sm) bg-muted animate-pulse" />
                  <div className="h-3 w-20 rounded-(--radius-ui-sm) bg-muted animate-pulse" />
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {!isLoading && shares.length === 0 && (
        <Card>
          <CardContent className="flex flex-col items-center justify-center py-16 text-muted-foreground">
            <div className="h-16 w-16 rounded-full bg-muted flex items-center justify-center mb-4">
              <Link2 className="h-8 w-8 opacity-40" />
            </div>
            <p className="text-base font-medium">还没有分享</p>
            <p className="text-sm mt-1">在文件列表中点击分享按钮创建一条分享链接</p>
          </CardContent>
        </Card>
      )}

      {shares.length > 0 && (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
            {shares.map((share, index) => {
              const meta = getFileMeta(share)
              const Icon = meta.icon
              const isRevoked = share.status !== 1
              const shareUrl = `/share/${share.shareCode}`
              const fullUrl = `${window.location.origin}${shareUrl}`

              return (
                <Card
                  key={share.id}
                  className={`group relative overflow-hidden transition-all duration-200 hover:shadow-md ${
                    isRevoked ? 'opacity-70 grayscale-[0.35]' : 'hover:-translate-y-0.5'
                  }`}
                >
                  {/* 顶部彩色条 */}
                  <div className={`h-1.5 w-full bg-gradient-to-r ${meta.stripe}`} />

                  <CardContent className="p-5 space-y-4">
                    {/* 头部：图标 + 信息 + 状态 */}
                    <div className="flex items-start gap-4">
                      <div className={`h-12 w-12 shrink-0 rounded-(--radius-ui-card) ${meta.bg} flex items-center justify-center`}>
                        <Icon className={`h-6 w-6 ${meta.color}`} />
                      </div>
                      <div className="min-w-0 flex-1 pt-0.5">
                        <p className="text-sm font-semibold truncate" title={share.fileName}>
                          {share.fileName}
                        </p>
                        <p className="text-xs text-muted-foreground mt-0.5">
                          {formatSize(share.fileSize)}
                        </p>
                      </div>
                      <div className="flex flex-col items-end gap-1.5 shrink-0">
                        <ShareTypeBadge shareType={share.shareType} />
                        <StatusBadge status={share.status} />
                      </div>
                    </div>

                    {/* 分享链接 */}
                    <div className="flex items-center gap-2">
                      <div className="flex-1 min-w-0 flex items-center gap-2 rounded-(--radius-ui-card) border bg-muted/40 px-3 py-2 text-xs transition-colors group-hover:bg-muted/60">
                        <Link2 className="h-3.5 w-3.5 shrink-0 text-muted-foreground" />
                        <code className="truncate select-all text-foreground/90">{fullUrl}</code>
                      </div>
                      <Button
                        variant="outline"
                        size="icon"
                        className="h-8 w-8 shrink-0"
                        onClick={() => copyLink(share.shareCode, index)}
                        title="复制链接"
                      >
                        {copyIndex === index ? (
                          <Check className="h-3.5 w-3.5 text-green-600" />
                        ) : (
                          <Copy className="h-3.5 w-3.5" />
                        )}
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        className="h-8 w-8 shrink-0"
                        onClick={() => openLink(share.shareCode)}
                        title="打开链接"
                      >
                        <ExternalLink className="h-3.5 w-3.5" />
                      </Button>
                    </div>

                    {/* 统计信息 */}
                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1.5 text-xs text-muted-foreground">
                      <span className="inline-flex items-center gap-1" title="下载次数">
                        <Download className="h-3.5 w-3.5" />
                        {share.downloadCount} / {share.downloadLimit > 0 ? share.downloadLimit : '不限'}
                      </span>
                      {share.expireAt && (
                        <span className="inline-flex items-center gap-1" title="过期时间">
                          <Calendar className="h-3.5 w-3.5" />
                          {formatDateOnly(share.expireAt)}
                        </span>
                      )}
                      {share.created && (
                        <span className="inline-flex items-center gap-1" title="创建时间">
                          <Clock className="h-3.5 w-3.5" />
                          {formatDateOnly(share.created)}
                        </span>
                      )}
                    </div>

                    {/* 备注 */}
                    {share.remark && (
                      <div className="flex items-start gap-1.5 rounded-(--radius-ui-btn) bg-muted/40 px-3 py-2 text-xs text-muted-foreground">
                        <AlertCircle className="h-3.5 w-3.5 shrink-0 mt-0.5" />
                        <span className="line-clamp-2">{share.remark}</span>
                      </div>
                    )}

                    {/* 操作区 */}
                    {!isRevoked && (
                      <div className="pt-1">
                        <Button
                          variant="outline"
                          size="sm"
                          className="w-full text-destructive hover:bg-destructive/5 hover:text-destructive"
                          onClick={() => handleRevoke(share.id)}
                        >
                          <Trash2 className="mr-1.5 h-3.5 w-3.5" />
                          撤销分享
                        </Button>
                      </div>
                    )}
                  </CardContent>
                </Card>
              )
            })}
          </div>

          {/* 分页 */}
          {pageData?.data && pageData.data.totalPage > 1 && (
            <div className="flex items-center justify-center gap-2 pt-2">
              <Button
                variant="outline"
                size="sm"
                disabled={pageNum <= 1}
                onClick={() => setPageNum(p => Math.max(1, p - 1))}
              >
                上一页
              </Button>
              <span className="text-sm text-muted-foreground min-w-[4rem] text-center">
                {pageNum} / {pageData.data.totalPage}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={pageNum >= pageData.data.totalPage}
                onClick={() => setPageNum(p => p + 1)}
              >
                下一页
              </Button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
