'use client'

import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { ChevronDown, Download, FileText, Image as ImageIcon, Loader2 } from 'lucide-react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { taskApi, type PmTaskAttachmentVO } from './task.data'

const IMAGE_EXTENSIONS = ['png', 'jpg', 'jpeg', 'gif', 'webp', 'bmp', 'svg', 'avif']

/** 是否为可预览图片（按 mimeType 优先，兜底按扩展名） */
export function isImageAttachment(att: Pick<PmTaskAttachmentVO, 'fileName' | 'mimeType'>) {
  if (att.mimeType?.toLowerCase().startsWith('image/')) return true
  const name = (att.fileName ?? '').toLowerCase()
  return IMAGE_EXTENSIONS.some((ext) => name.endsWith(`.${ext}`))
}

/** 文件大小展示：B / KB / MB */
export function formatFileSize(size?: number | null) {
  if (!size || size < 0) return ''
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${Math.ceil(size / 1024)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

/** 只信任站内相对路径（排除 // 与 /\ 形式），防止把 Bearer token 发往外部地址 */
function attachmentUrl(att: PmTaskAttachmentVO) {
  const url = att.downloadUrl
  if (url && /^\/(?![/\\])/.test(url)) return url
  return taskApi.getDownloadUrl(att.id)
}

async function fetchAttachmentBlob(att: PmTaskAttachmentVO) {
  return taskApi.attachmentBlob(attachmentUrl(att))
}

/** 受控下载：带登录态拉 Blob 后触发浏览器保存（下载端点要 Bearer token，a[href] 直链会 401） */
export async function downloadAttachmentFile(att: PmTaskAttachmentVO) {
  const blob = await fetchAttachmentBlob(att)
  const objectUrl = URL.createObjectURL(blob)
  try {
    const link = document.createElement('a')
    link.href = objectUrl
    link.download = att.fileName || 'attachment'
    document.body.appendChild(link)
    link.click()
    link.remove()
  } finally {
    // 延迟释放：部分浏览器在同步 revoke 后会取消下载
    setTimeout(() => {
      try {
        if (typeof URL.revokeObjectURL === 'function') URL.revokeObjectURL(objectUrl)
      } catch {
        // 忽略释放失败：blob 地址已不可用
      }
    }, 1000)
  }
}

const PREVIEW_WIDTH = 280
const PREVIEW_HEIGHT = 232

/** 证据条目：图片支持点击文件名折叠/展开内联大图，悬浮时额外提供快速预览 */
function EvidenceListItem({ att, action }: { att: PmTaskAttachmentVO; action: ReactNode }) {
  const isImage = isImageAttachment(att)
  const size = formatFileSize(att.fileSize)
  const displayName = att.fileName || att.fileId
  const anchorRef = useRef<HTMLButtonElement>(null)
  const [hovered, setHovered] = useState(false)
  const [expanded, setExpanded] = useState(false)
  const [position, setPosition] = useState<{ top: number; left: number } | null>(null)
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [failed, setFailed] = useState(false)
  const requestedRef = useRef(false)

  useEffect(() => {
    return () => {
      if (previewUrl && typeof URL.revokeObjectURL === 'function') {
        URL.revokeObjectURL(previewUrl)
      }
    }
  }, [previewUrl])

  const load = useCallback(async () => {
    if (requestedRef.current) return
    requestedRef.current = true
    setLoading(true)
    setFailed(false)
    try {
      const blob = await fetchAttachmentBlob(att)
      setPreviewUrl(URL.createObjectURL(blob))
    } catch {
      requestedRef.current = false
      setFailed(true)
    } finally {
      setLoading(false)
    }
  }, [att])

  const showHoverPreview = () => {
    if (!isImage || expanded) return
    const rect = anchorRef.current?.getBoundingClientRect()
    if (rect) {
      let left = rect.left
      if (left + PREVIEW_WIDTH > window.innerWidth - 8) {
        left = Math.max(8, window.innerWidth - PREVIEW_WIDTH - 8)
      }
      let top = rect.bottom + 8
      if (top + PREVIEW_HEIGHT > window.innerHeight - 8) {
        top = Math.max(8, rect.top - PREVIEW_HEIGHT - 8)
      }
      setPosition({ top, left })
    }
    setHovered(true)
    void load()
  }

  const hideHoverPreview = () => setHovered(false)

  const toggleExpanded = () => {
    if (!isImage) return
    setHovered(false)
    const next = !expanded
    setExpanded(next)
    if (next) void load()
  }

  const summary = (
    <span className="flex min-w-0 items-center gap-1.5">
      {isImage ? (
        <ImageIcon className="size-3.5 shrink-0 text-primary" />
      ) : (
        <FileText className="size-3.5 shrink-0 text-muted-foreground" />
      )}
      <span className="min-w-0 truncate text-xs text-foreground">{displayName}</span>
      {size && <span className="shrink-0 text-[11px] text-muted-foreground">{size}</span>}
      {isImage && (
        <ChevronDown
          className={`size-3 shrink-0 text-muted-foreground transition-transform ${expanded ? 'rotate-180' : ''}`}
          aria-hidden="true"
        />
      )}
    </span>
  )

  return (
    <li className="rounded-(--radius-ui-btn) border border-border bg-muted/30">
      <div className="flex items-center justify-between gap-2 px-2.5 py-1.5">
        {isImage ? (
          <button
            ref={anchorRef}
            type="button"
            aria-expanded={expanded}
            aria-label={`${expanded ? '折叠' : '展开'}图片预览：${displayName}`}
            title={expanded ? '点击折叠图片预览' : '悬浮预览图片，点击展开'}
            className="flex min-w-0 flex-1 cursor-pointer items-center rounded-sm text-left transition-colors hover:text-primary focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
            onMouseEnter={showHoverPreview}
            onMouseLeave={hideHoverPreview}
            onFocus={showHoverPreview}
            onBlur={hideHoverPreview}
            onClick={toggleExpanded}
          >
            {summary}
          </button>
        ) : (
          <span className="flex min-w-0 flex-1 items-center gap-1.5">{summary}</span>
        )}
        {action}
      </div>
      {isImage && expanded && (
        <div
          role="region"
          aria-label={`图片预览：${displayName}`}
          className="border-t border-border px-2.5 py-2"
        >
          {loading && (
            <div className="flex h-32 items-center justify-center text-xs text-muted-foreground">
              预览加载中...
            </div>
          )}
          {!loading && failed && (
            <div className="flex h-32 items-center justify-center text-xs text-destructive">
              预览加载失败
            </div>
          )}
          {!loading && !failed && previewUrl && (
            // 预览地址是受控下载得到的 blob: URL，无法交给 next/image 优化
            // eslint-disable-next-line @next/next/no-img-element
            <img
              src={previewUrl}
              alt={displayName}
              className="mx-auto block max-h-[360px] max-w-full rounded object-contain"
            />
          )}
        </div>
      )}
      {hovered &&
        !expanded &&
        isImage &&
        position &&
        createPortal(
          <div
            role="tooltip"
            aria-label={`图片预览：${displayName}`}
            className="pointer-events-none fixed z-[100] rounded-lg border border-border bg-background p-2 shadow-lg"
            style={{ top: position.top, left: position.left, width: PREVIEW_WIDTH }}
          >
            {loading && (
              <div className="flex h-40 items-center justify-center text-xs text-muted-foreground">
                预览加载中...
              </div>
            )}
            {!loading && failed && (
              <div className="flex h-40 items-center justify-center text-xs text-destructive">
                预览加载失败
              </div>
            )}
            {!loading && !failed && previewUrl && (
              // 预览地址是受控下载得到的 blob: URL，无法交给 next/image 优化
              // eslint-disable-next-line @next/next/no-img-element
              <img
                src={previewUrl}
                alt={displayName}
                className="max-h-[200px] w-full object-contain"
              />
            )}
            <div className="mt-1 truncate text-center text-[11px] text-muted-foreground">
              {displayName}
            </div>
          </div>,
          document.body,
        )}
    </li>
  )
}

/** 已上传证据列表：展示文件名/大小，图片点击文件名折叠展开预览、悬浮快速预览，全部支持受控下载 */
export function TaskEvidenceList({ attachments }: { attachments: PmTaskAttachmentVO[] }) {
  const [downloadingId, setDownloadingId] = useState<string | null>(null)

  if (attachments.length === 0) return null

  const handleDownload = async (att: PmTaskAttachmentVO) => {
    setDownloadingId(att.id)
    try {
      await downloadAttachmentFile(att)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : '下载失败')
    } finally {
      setDownloadingId(null)
    }
  }

  return (
    <ul className="space-y-1.5" aria-label="已上传的验收证据">
      {attachments.map((att) => (
        <EvidenceListItem
          key={att.id}
          att={att}
          action={
            <Button
              type="button"
              variant="ghost"
              size="sm"
              className="h-6 shrink-0 px-2 text-[11px]"
              aria-label={`下载证据：${att.fileName || att.fileId}`}
              disabled={downloadingId === att.id}
              onClick={() => void handleDownload(att)}
            >
              {downloadingId === att.id ? (
                <Loader2 className="mr-1 size-3 animate-spin" />
              ) : (
                <Download className="mr-1 size-3" />
              )}
              下载
            </Button>
          }
        />
      ))}
    </ul>
  )
}
