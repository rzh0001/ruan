'use client'

import { useState, useCallback, useEffect, useRef } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import Image from 'next/image'
import { toast } from 'sonner'
import {
  Upload, FolderPlus, File, Trash2, Star, Download, Eye,
  MoreHorizontal, Search, Image as ImageIcon, FileText, FileArchive,
  FileSpreadsheet, ChevronRight, Folder, Grid3X3, List as ListIcon,
  Link2, Globe, Copy, Check, RefreshCw, Lock,
  Music, FileCode,
} from 'lucide-react'
import { formatDateTime, formatDateOnly } from '@/modules/commons/utils/date-utils'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Card, CardContent } from '@/components/ui/card'
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter } from '@/components/ui/dialog'
import {
  useFolderList, useUserFilePage, useCreateFolder,
  useRemoveUserFile, useToggleFavorite, useCreateShare,
} from './file.hooks'
import { fileApi } from './file.api'
import { ShareManagePage } from './ShareManagePage'

const MAX_TEXT_PREVIEW_SIZE = 5 * 1024 * 1024 // 5MB

const TEXT_MIMES = new Set([
  'application/json',
  'application/javascript',
  'application/typescript',
  'application/xml',
  'application/x-yaml',
  'application/x-sh',
  'application/x-javascript',
])

type ViewMode = 'grid' | 'list'

export function FilePage() {
  const [viewMode, setViewMode] = useState<ViewMode>('grid')
  const [currentFolderId, setCurrentFolderId] = useState<string>('')
  const [searchText, setSearchText] = useState('')
  const [showFavorites, setShowFavorites] = useState(false)
  const [showShareList, setShowShareList] = useState(false)
  const [pageNum, setPageNum] = useState(1)
  const [copyOk, setCopyOk] = useState(false)
  const [folderDialogOpen, setFolderDialogOpen] = useState(false)
  const [folderName, setFolderName] = useState('')
  const [previewFileId, setPreviewFileId] = useState<string | null>(null)
  const [previewBlobUrl, setPreviewBlobUrl] = useState<string | null>(null)
  const [previewMimeType, setPreviewMimeType] = useState('')
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewError, setPreviewError] = useState<string | null>(null)
  const [previewTextContent, setPreviewTextContent] = useState<string | null>(null)
  const [previewTextLoading, setPreviewTextLoading] = useState(false)
  const [shareDialogOpen, setShareDialogOpen] = useState(false)
  const [shareFileId, setShareFileId] = useState<string>('')
  const [shareType, setShareType] = useState<number>(1)
  const [sharePassword, setSharePassword] = useState('')
  const [shareExpireDays, setShareExpireDays] = useState<number>(0)
  const [shareDownloadLimit, setShareDownloadLimit] = useState<number>(0)
  const [shareRemark, setShareRemark] = useState('')
  const [uploadDialogOpen, setUploadDialogOpen] = useState(false)
  const [uploadFiles, setUploadFiles] = useState<File[]>([])
  const [uploading, setUploading] = useState(false)
  const [uploadCurrentIndex, setUploadCurrentIndex] = useState(-1)
  const [uploadResults, setUploadResults] = useState<{ name: string; success: boolean; error?: string }[]>([])
  const uploadInputRef = useRef<HTMLInputElement>(null)
  const queryClient = useQueryClient()

  const { data: folders } = useFolderList()
  const { data: filePage, isLoading, refetch } = useUserFilePage({
    pageNum,
    pageSize: 20,
    folderId: currentFolderId || undefined,
    fileName: searchText || undefined,
    isFavorite: showFavorites || undefined,
  })
  const createFolder = useCreateFolder()
  const removeUserFile = useRemoveUserFile()
  const toggleFav = useToggleFavorite()
  const createShare = useCreateShare()

  const files = filePage?.data?.records ?? []

  const handleUploadSelect = useCallback((e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files ?? [])
    if (!files.length) return
    setUploadFiles(prev => [...prev, ...files])
    setUploadResults([])
    if (e.target) e.target.value = ''
  }, [])

  const handleRemoveUploadFile = useCallback((index: number) => {
    setUploadFiles(prev => prev.filter((_, i) => i !== index))
  }, [])

  const handleUploadConfirm = async () => {
    if (!uploadFiles.length) return
    setUploading(true)
    setUploadResults([])
    setUploadCurrentIndex(0)
    const results: { name: string; success: boolean; error?: string }[] = []
    for (let i = 0; i < uploadFiles.length; i++) {
      const file = uploadFiles[i]
      setUploadCurrentIndex(i)
      try {
        const res = await fileApi.upload(file, undefined, currentFolderId || undefined)
        results.push({ name: file.name, success: true })
        setUploadResults([...results])
        if (res.data) toast.success(`上传成功: ${res.data.fileName}`)
      } catch (err) {
        const e = err as { response?: { data?: { msg?: string } }; message?: string } | null
        const msg = e?.response?.data?.msg || e?.message || '上传失败'
        results.push({ name: file.name, success: false, error: msg })
        setUploadResults([...results])
      }
    }
    setUploadCurrentIndex(uploadFiles.length)
    setUploading(false)
    await queryClient.invalidateQueries({ queryKey: ['userFiles'] })
    refetch()
  }

  const handleUploadDialogClose = (open: boolean) => {
    if (!open && !uploading) {
      setUploadDialogOpen(false)
      setUploadFiles([])
      setUploadResults([])
      setUploadCurrentIndex(-1)
    }
  }

  const handleDelete = async (userFileId: string) => {
    try {
      await removeUserFile.mutateAsync(userFileId)
      toast.success('已删除')
    } catch {
      toast.error('删除失败')
    }
  }

  const handleOpenShareDialog = (fileId: string) => {
    setShareFileId(fileId)
    setShareType(1)
    setSharePassword('')
    setShareExpireDays(0)
    setShareDownloadLimit(0)
    setShareRemark('')
    setShareDialogOpen(true)
  }

  const handleCreateShare = async () => {
    const expireAt = shareExpireDays > 0
      ? formatDateTime(new Date(Date.now() + shareExpireDays * 86400000))
      : undefined
    try {
      await createShare.mutateAsync({
        fileId: shareFileId,
        shareType,
        password: shareType === 2 ? sharePassword || undefined : undefined,
        expireAt,
        downloadLimit: shareDownloadLimit > 0 ? shareDownloadLimit : undefined,
        remark: shareRemark || undefined,
      })
      setShareDialogOpen(false)
    } catch {
      toast.error('创建分享失败')
    }
  }

  const handlePreview = useCallback(async (fileId: string) => {
    setPreviewFileId(fileId)
    setPreviewLoading(true)
    setPreviewError(null)
    setPreviewBlobUrl(null)
    setPreviewTextContent(null)
    setPreviewTextLoading(false)
    try {
      const res = await fileApi.getPreviewBlob(fileId)
      const blob = res.data
      if (blob instanceof Blob) {
        const url = URL.createObjectURL(blob)
        setPreviewBlobUrl(url)
        setPreviewMimeType(blob.type)
        // 文本/代码文件提取内容
        const mime = blob.type
        const isText = mime.startsWith('text/') || TEXT_MIMES.has(mime)
        if (isText && blob.size <= MAX_TEXT_PREVIEW_SIZE) {
          setPreviewTextLoading(true)
          const text = await blob.text()
          setPreviewTextContent(text)
          setPreviewTextLoading(false)
        }
      }
    } catch {
      setPreviewError('文件预览失败')
    }
    setPreviewLoading(false)
  }, [])

  // Revoke blob URL when dialog closes
  useEffect(() => {
    return () => {
      if (previewBlobUrl) URL.revokeObjectURL(previewBlobUrl)
    }
  }, [previewBlobUrl])

  const copyShareLink = async (shareCode: string) => {
    const link = `${window.location.origin}/share/${shareCode}`
    try {
      await navigator.clipboard.writeText(link)
      setCopyOk(true)
      setTimeout(() => setCopyOk(false), 2000)
      toast.success('链接已复制')
    } catch {
      toast.error('复制失败')
    }
  }

  const formatSize = (bytes: number) => {
    if (bytes < 1024) return `${bytes} B`
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
  }

  const getFileIcon = (ext?: string) => {
    if (!ext) return <File className="h-8 w-8 text-muted-foreground/60" />
    const imageExts = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg']
    const docExts = ['pdf', 'doc', 'docx']
    const sheetExts = ['xls', 'xlsx', 'csv']
    const archiveExts = ['zip', 'rar', '7z', 'tar', 'gz']
    if (imageExts.includes(ext)) return <ImageIcon className="h-8 w-8 text-blue-500" />
    if (docExts.includes(ext)) return <FileText className="h-8 w-8 text-red-500" />
    if (sheetExts.includes(ext)) return <FileSpreadsheet className="h-8 w-8 text-green-500" />
    if (archiveExts.includes(ext)) return <FileArchive className="h-8 w-8 text-yellow-500" />
    return <File className="h-8 w-8 text-muted-foreground/60" />
  }

  return (
    <div className="space-y-4">
      {/* 顶部操作栏 */}
      <div className="flex items-center justify-between gap-4">
        <div className="flex items-center gap-2">
          <h1 className="text-2xl font-bold whitespace-nowrap">我的文件</h1>
          <div className="flex items-center gap-1 text-sm text-muted-foreground ml-4">
            <button onClick={() => { setCurrentFolderId(''); setPageNum(1) }}
              className="hover:text-foreground transition-colors">
              全部文件
            </button>
            {currentFolderId !== '' && folders?.data?.map(f => f.id === currentFolderId && (
              <>
                <ChevronRight className="h-3 w-3" />
                <span className="text-foreground">{f.name}</span>
              </>
            ))}
          </div>
        </div>
        <div className="flex items-center gap-2">
          <div className="relative">
            <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-muted-foreground" />
            <Input
              placeholder="搜索文件..."
              value={searchText}
              onChange={e => { setSearchText(e.target.value); setPageNum(1) }}
              className="pl-8 w-60"
            />
          </div>
          <Button variant="outline" size="icon" onClick={() => refetch()} title="刷新">
            <RefreshCw className={`h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
          </Button>
          <Button variant="outline" size="icon" onClick={() => setViewMode(viewMode === 'grid' ? 'list' : 'grid')}>
            {viewMode === 'grid' ? <ListIcon className="h-4 w-4" /> : <Grid3X3 className="h-4 w-4" />}
          </Button>
          <Button onClick={() => setUploadDialogOpen(true)}>
            <Upload className="h-4 w-4" />
            上传文件
          </Button>
        </div>
      </div>

      {/* 文件夹 + 文件区域 */}
      <div className="flex gap-4">
        {/* 文件夹侧边栏 */}
        <Card className="w-48 shrink-0">
          <CardContent className="p-3 space-y-1">
            <div className="flex items-center justify-between mb-2">
              <span className="text-sm font-medium text-muted-foreground">文件夹</span>
              <Button variant="ghost" size="icon" className="h-6 w-6"
                onClick={() => { setFolderName(''); setFolderDialogOpen(true) }}>
                <FolderPlus className="h-4 w-4" />
              </Button>
            </div>
            <button
              onClick={() => { setCurrentFolderId(''); setPageNum(1) }}
              className={`w-full text-left px-2 py-1.5 text-sm flex items-center gap-2
                ${currentFolderId === '' ? 'bg-primary/10 text-primary' : 'hover:bg-muted'}`}
            >
              <Folder className="h-4 w-4" />
              全部文件
            </button>
            <button
              onClick={() => { setShowFavorites(s => !s); setCurrentFolderId(''); setPageNum(1) }}
              className={`w-full text-left px-2 py-1.5 text-sm flex items-center gap-2
                ${showFavorites ? 'bg-amber-50 text-amber-600 dark:bg-amber-950/30 dark:text-amber-400' : 'hover:bg-muted'}`}
            >
              <Star className={`h-4 w-4 ${showFavorites ? 'fill-amber-400 text-amber-400' : ''}`} />
              我的收藏
            </button>
            <button
              onClick={() => { setShowShareList(s => !s); setCurrentFolderId(''); setPageNum(1) }}
              className={`w-full text-left px-2 py-1.5 text-sm flex items-center gap-2
                ${showShareList ? 'bg-primary/10 text-primary' : 'hover:bg-muted'}`}
            >
              <Link2 className="h-4 w-4" />
              我的分享
            </button>
            {folders?.data?.map(folder => (
              <button
                key={folder.id}
                onClick={() => { setCurrentFolderId(folder.id); setPageNum(1) }}
                className={`w-full text-left px-2 py-1.5 text-sm flex items-center gap-2 truncate
                  ${currentFolderId === folder.id ? 'bg-primary/10 text-primary' : 'hover:bg-muted'}`}
              >
                <Folder className="h-4 w-4 shrink-0" />
                <span className="truncate">{folder.name}</span>
              </button>
            ))}
          </CardContent>
        </Card>

        {/* 文件列表 */}
        <div className="flex-1 min-w-0">
          {showShareList ? (
            <ShareManagePage />
          ) : viewMode === 'grid' ? (
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-3">
              {files.map(file => (
                <Card key={file.userFileId} className="group hover:shadow-md transition-shadow">
                  <CardContent className="p-2">
                    <div className="h-14 flex items-center justify-center bg-muted/30 rounded-(--radius-ui-card) mb-1.5 relative">
                      {file.isPublic && (
                        <span className="absolute top-0.5 left-0.5 z-10">
                          <Globe className="h-3 w-3 text-green-500" />
                        </span>
                      )}
                      {file.isShared && (
                        <span className="absolute bottom-0.5 right-0.5 z-10">
                          <Link2 className="h-3 w-3 text-blue-500" />
                        </span>
                      )}
                      {getFileIcon(file.extension)}
                      <div className="absolute top-0.5 right-0.5 opacity-0 group-hover:opacity-100 transition-opacity">
                        <DropdownMenu>
                          <DropdownMenuTrigger asChild>
                            <Button variant="secondary" size="icon" className="h-6 w-6">
                              <MoreHorizontal className="h-3 w-3" />
                            </Button>
                          </DropdownMenuTrigger>
                          <DropdownMenuContent align="end" className="w-40">
                            <DropdownMenuItem onClick={() => handlePreview(file.fileId)}>
                              <Eye className="mr-2 h-4 w-4 text-foreground" /> 预览
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => window.open(fileApi.getDownloadUrl(file.fileId))}>
                              <Download className="mr-2 h-4 w-4 text-foreground" /> 下载
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => toggleFav.mutate(file.userFileId)}>
                              <Star className="mr-2 h-4 w-4 text-foreground" /> 收藏
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => handleOpenShareDialog(file.fileId)}>
                              <Link2 className="mr-2 h-4 w-4 text-foreground" /> 分享
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => handleDelete(file.userFileId)} variant="destructive">
                              <Trash2 className="mr-2 h-4 w-4" /> 删除
                            </DropdownMenuItem>
                          </DropdownMenuContent>
                        </DropdownMenu>
                      </div>
                    </div>
                    <div className="flex items-center gap-1">
                      <p className="text-xs truncate flex-1 min-w-0" title={file.fileName}>{file.fileName}</p>
                      {file.isFavorite && (
                        <Star className="h-3 w-3 fill-amber-400 text-amber-400 shrink-0" />
                      )}
                    </div>
                    <p className="text-[11px] text-muted-foreground mt-0.5">{formatSize(file.fileSize)}</p>
                  </CardContent>
                </Card>
              ))}
              {files.length === 0 && !isLoading && (
                <div className="col-span-full flex flex-col items-center justify-center py-16 text-muted-foreground">
                  <Upload className="h-12 w-12 mb-4 opacity-40" />
                  <p>还没有文件，点击上方按钮上传</p>
                </div>
              )}
            </div>
          ) : (
            <div className="border">
              <table className="w-full">
                <thead>
                  <tr className="border-b bg-muted/50">
                    <th className="text-left px-4 py-2 text-sm font-medium text-muted-foreground whitespace-nowrap">文件名</th>
                    <th className="text-left px-4 py-2 text-sm font-medium text-muted-foreground whitespace-nowrap">大小</th>
                    <th className="text-left px-4 py-2 text-sm font-medium text-muted-foreground whitespace-nowrap">类型</th>
                    <th className="text-left px-4 py-2 text-sm font-medium text-muted-foreground whitespace-nowrap">上传时间</th>
                    <th className="w-24 px-4 py-2" />
                  </tr>
                </thead>
                <tbody>
                  {files.map(file => (
                    <tr key={file.userFileId} className="border-b last:border-0 hover:bg-muted/30">
                      <td className="px-4 py-2.5">
                        <div className="flex items-center gap-2">
                          {getFileIcon(file.extension)}
                          <span className="text-sm truncate max-w-[280px]">{file.fileName}</span>
                          {file.isFavorite && (
                            <Star className="h-3 w-3 fill-amber-400 text-amber-400 shrink-0" />
                          )}
                          {file.isPublic && (
                            <Globe className="h-3 w-3 text-green-500 shrink-0" />
                          )}
                          {file.isShared && (
                            <Link2 className="h-3 w-3 text-blue-500 shrink-0" />
                          )}
                        </div>
                      </td>
                      <td className="px-4 py-2.5 text-sm text-muted-foreground whitespace-nowrap">{formatSize(file.fileSize)}</td>
                      <td className="px-4 py-2.5 text-sm text-muted-foreground whitespace-nowrap">{file.extension?.toUpperCase()}</td>
                      <td className="px-4 py-2.5 text-sm text-muted-foreground whitespace-nowrap">
                        {formatDateOnly(file.created)}
                      </td>
                      <td className="px-4 py-2.5">
                        <DropdownMenu>
                          <DropdownMenuTrigger asChild>
                            <Button variant="ghost" size="icon" className="h-7 w-7">
                              <MoreHorizontal className="h-3 w-3" />
                            </Button>
                          </DropdownMenuTrigger>
                          <DropdownMenuContent align="end" className="w-40">
                            <DropdownMenuItem onClick={() => handlePreview(file.fileId)}>
                              <Eye className="mr-2 h-4 w-4 text-foreground" /> 预览
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => window.open(fileApi.getDownloadUrl(file.fileId))}>
                              <Download className="mr-2 h-4 w-4 text-foreground" /> 下载
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => toggleFav.mutate(file.userFileId)}>
                              <Star className="mr-2 h-4 w-4 text-foreground" /> 收藏
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => handleOpenShareDialog(file.fileId)}>
                              <Link2 className="mr-2 h-4 w-4 text-foreground" /> 分享
                            </DropdownMenuItem>
                            <DropdownMenuItem onClick={() => handleDelete(file.userFileId)} variant="destructive">
                              <Trash2 className="mr-2 h-4 w-4" /> 删除
                            </DropdownMenuItem>
                          </DropdownMenuContent>
                        </DropdownMenu>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {/* 分页 */}
          {filePage?.data && filePage.data.totalPage > 1 && (
            <div className="flex items-center justify-center gap-2 mt-4">
              <Button variant="outline" size="sm" disabled={pageNum <= 1}
                onClick={() => setPageNum(p => Math.max(1, p - 1))}>
                上一页
              </Button>
              <span className="text-sm text-muted-foreground">
                {pageNum} / {filePage.data.totalPage}
              </span>
              <Button variant="outline" size="sm"
                disabled={pageNum >= filePage.data.totalPage}
                onClick={() => setPageNum(p => p + 1)}>
                下一页
              </Button>
            </div>
          )}
        </div>
      </div>

      {/* 新建文件夹弹窗 */}
      <Dialog open={folderDialogOpen} onOpenChange={setFolderDialogOpen}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>新建文件夹</DialogTitle>
          </DialogHeader>
          <Input
            placeholder="文件夹名称"
            value={folderName}
            onChange={e => setFolderName(e.target.value)}
            onKeyDown={e => {
              if (e.key === 'Enter' && folderName.trim()) {
                createFolder.mutate({ name: folderName.trim() })
                setFolderDialogOpen(false)
              }
            }}
          />
          <DialogFooter>
            <Button variant="outline" onClick={() => setFolderDialogOpen(false)}>取消</Button>
            <Button onClick={() => {
              if (folderName.trim()) {
                createFolder.mutate({ name: folderName.trim() })
                setFolderDialogOpen(false)
              }
            }}>确认</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* 分享结果弹窗 */}
      <Dialog open={createShare.isSuccess || createShare.isPending} onOpenChange={o => { if (!o) createShare.reset() }}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>分享文件</DialogTitle>
          </DialogHeader>
          <div className="space-y-4">
            {createShare.data?.data && (
              <>
                <a href={`${window.location.origin}/share/${createShare.data.data.shareCode}`}
                   target="_blank" rel="noopener noreferrer"
                   className="flex items-center gap-2 p-3 bg-muted rounded-(--radius-ui-card) hover:bg-muted/80 transition-colors">
                  <Link2 className="h-4 w-4 text-primary shrink-0" />
                  <code className="text-xs break-all select-all text-primary underline">
                    {window.location.origin}/share/{createShare.data.data.shareCode}
                  </code>
                </a>
                <Button className="w-full" onClick={() => copyShareLink(createShare.data.data.shareCode)}>
                  {copyOk ? <Check className="mr-2 h-4 w-4" /> : <Copy className="mr-2 h-4 w-4" />}
                  {copyOk ? '已复制' : '复制链接'}
                </Button>
              </>
            )}
            {createShare.isPending && (
              <p className="text-sm text-muted-foreground text-center py-4">创建中...</p>
            )}
            <Button variant="outline" className="w-full" onClick={() => createShare.reset()}>
              关闭
            </Button>
          </div>
        </DialogContent>
      </Dialog>

      {/* 分享设置弹窗 */}
      <Dialog open={shareDialogOpen} onOpenChange={setShareDialogOpen}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>分享文件</DialogTitle>
          </DialogHeader>
          <div className="space-y-4">
            {/* 分享类型 */}
            <div>
              <span className="text-sm font-medium mb-2 block">分享方式</span>
              <div className="flex gap-3">
                <label className={`flex-1 flex items-center gap-2 border rounded-(--radius-ui-card) px-3 py-2.5 cursor-pointer text-sm
                  ${shareType === 1 ? 'border-primary bg-primary/5 text-primary' : 'hover:bg-muted'}`}>
                  <input type="radio" name="shareType" value={1}
                    checked={shareType === 1}
                    onChange={() => setShareType(1)}
                    className="sr-only" />
                  <Globe className="h-4 w-4" />
                  公开分享
                </label>
                <label className={`flex-1 flex items-center gap-2 border rounded-(--radius-ui-card) px-3 py-2.5 cursor-pointer text-sm
                  ${shareType === 2 ? 'border-primary bg-primary/5 text-primary' : 'hover:bg-muted'}`}>
                  <input type="radio" name="shareType" value={2}
                    checked={shareType === 2}
                    onChange={() => setShareType(2)}
                    className="sr-only" />
                  <Lock className="h-4 w-4" />
                  密码保护
                </label>
              </div>
            </div>

            {/* 密码（密码保护时显示） */}
            {shareType === 2 && (
              <div>
                <span className="text-sm font-medium mb-1.5 block">访问密码</span>
                <Input
                  placeholder="设置密码"
                  value={sharePassword}
                  onChange={e => setSharePassword(e.target.value)}
                  maxLength={32}
                />
              </div>
            )}

            {/* 有效期 */}
            <div>
              <span className="text-sm font-medium mb-1.5 block">有效期</span>
              <div className="flex flex-wrap gap-2">
                {[
                  { label: '7天', days: 7 },
                  { label: '30天', days: 30 },
                  { label: '永久', days: 0 },
                ].map(opt => (
                  <button key={opt.days}
                    onClick={() => setShareExpireDays(opt.days)}
                    className={`px-3 py-1.5 text-sm rounded-(--radius-ui-btn) border transition-colors
                      ${shareExpireDays === opt.days
                        ? 'border-primary bg-primary/5 text-primary'
                        : 'hover:bg-muted'}`}>
                    {opt.label}
                  </button>
                ))}
              </div>
            </div>

            {/* 下载次数限制 */}
            <div>
              <span className="text-sm font-medium mb-1.5 block">下载次数</span>
              <div className="flex flex-wrap gap-2">
                {[
                  { label: '不限', limit: 0 },
                  { label: '10次', limit: 10 },
                  { label: '50次', limit: 50 },
                  { label: '100次', limit: 100 },
                ].map(opt => (
                  <button key={opt.limit}
                    onClick={() => setShareDownloadLimit(opt.limit)}
                    className={`px-3 py-1.5 text-sm rounded-(--radius-ui-btn) border transition-colors
                      ${shareDownloadLimit === opt.limit
                        ? 'border-primary bg-primary/5 text-primary'
                        : 'hover:bg-muted'}`}>
                    {opt.label}
                  </button>
                ))}
              </div>
            </div>

            {/* 备注 */}
            <div>
              <span className="text-sm font-medium mb-1.5 block">备注 <span className="text-muted-foreground font-normal">（可选）</span></span>
              <Input
                placeholder="添加备注说明"
                value={shareRemark}
                onChange={e => setShareRemark(e.target.value)}
                maxLength={500}
              />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setShareDialogOpen(false)}>取消</Button>
            <Button onClick={handleCreateShare} disabled={shareType === 2 && !sharePassword.trim()}>
              <Link2 className="mr-1.5 h-4 w-4" />
              创建分享
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* 上传文件弹窗 */}
      <Dialog open={uploadDialogOpen} onOpenChange={handleUploadDialogClose}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>上传文件</DialogTitle>
          </DialogHeader>
          <div className="space-y-4">
            {/* 选择按钮 */}
            <div className="flex items-center gap-3">
              <input
                ref={uploadInputRef}
                type="file"
                multiple
                onChange={handleUploadSelect}
                className="hidden"
              />
              <Button variant="outline" onClick={() => uploadInputRef.current?.click()} disabled={uploading}>
                <Upload className="h-4 w-4" />
                选择文件
              </Button>
              <span className="text-sm text-muted-foreground">
                {uploadFiles.length > 0 ? `已选择 ${uploadFiles.length} 个文件` : '尚未选择文件'}
              </span>
            </div>

            {/* 文件列表 */}
            {uploadFiles.length > 0 && (
              <div className="border rounded-(--radius-ui-card) divide-y max-h-60 overflow-y-auto">
                {uploadFiles.map((file, i) => {
                  const result = uploadResults[i]
                  const isCurrent = uploading && uploadCurrentIndex === i
                  const isPending = uploading && uploadCurrentIndex < i
                  const isDone = result != null
                  return (
                    <div key={`${file.name}-${file.size}-${i}`}
                      className={`flex items-center justify-between px-3 py-2 gap-3 transition-colors
                        ${isCurrent ? 'bg-primary/5' : ''}
                        ${result?.success ? 'bg-green-50 dark:bg-green-950/20' : ''}
                        ${result?.error ? 'bg-red-50 dark:bg-red-950/20' : ''}`}>
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-2">
                          <p className="text-sm truncate">{file.name}</p>
                          {isCurrent && <RefreshCw className="h-3.5 w-3.5 animate-spin text-primary shrink-0" />}
                        </div>
                        <p className="text-xs text-muted-foreground">
                          {(file.size / 1024 / 1024).toFixed(1)} MB
                        </p>
                      </div>
                      <div className="flex items-center gap-2 shrink-0">
                        {result?.success && <Check className="h-4 w-4 text-green-500" />}
                        {result?.error && (
                          <span className="text-xs text-destructive max-w-[200px] text-right" title={result.error}>
                            {result.error}
                          </span>
                        )}
                        {isPending && <span className="text-xs text-muted-foreground">等待中</span>}
                        {!isDone && !uploading && (
                          <Button variant="ghost" size="icon" className="h-7 w-7"
                            onClick={() => handleRemoveUploadFile(i)}>
                            <Trash2 className="h-3.5 w-3.5" />
                          </Button>
                        )}
                      </div>
                    </div>
                  )
                })}
              </div>
            )}

            {/* 全部完成提示 */}
            {uploadResults.length > 0 && uploadResults.length === uploadFiles.length && (
              <p className="text-sm text-green-600">
                全部上传完成：成功 {uploadResults.filter(r => r.success).length} 个
                {uploadResults.some(r => !r.success) && `，失败 ${uploadResults.filter(r => !r.success).length} 个`}
              </p>
            )}
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => handleUploadDialogClose(false)} disabled={uploading}>
              {uploadResults.length === uploadFiles.length && uploadFiles.length > 0 ? '完成' : '取消'}
            </Button>
            {(!uploadResults.length || uploadResults.length < uploadFiles.length) && (
              <Button onClick={handleUploadConfirm} disabled={uploadFiles.length === 0 || uploading}>
                {uploading ? (
                  <><RefreshCw className="mr-1.5 h-4 w-4 animate-spin" />上传中...</>
                ) : (
                  <><Upload className="mr-1.5 h-4 w-4" />上传 {uploadFiles.length > 0 ? `(${uploadFiles.length})` : ''}</>
                )}
              </Button>
            )}
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* 文件预览弹窗 */}
      <Dialog open={previewFileId !== null} onOpenChange={(open) => {
        if (!open) {
          setPreviewFileId(null)
          if (previewBlobUrl) {
            URL.revokeObjectURL(previewBlobUrl)
            setPreviewBlobUrl(null)
          }
          setPreviewError(null)
          setPreviewLoading(false)
          setPreviewTextContent(null)
          setPreviewTextLoading(false)
        }
      }}>
        <DialogContent className="sm:max-w-4xl h-[75vh] flex flex-col">
          <DialogHeader>
            <DialogTitle>文件预览</DialogTitle>
          </DialogHeader>
          <div className="flex-1 flex items-center justify-center min-h-0 bg-muted/10 rounded-(--radius-ui-card)">
            {previewLoading && (
              <div className="flex flex-col items-center gap-2 text-muted-foreground">
                <RefreshCw className="h-8 w-8 animate-spin" />
                <span className="text-sm">加载中...</span>
              </div>
            )}
            {previewError && !previewLoading && (
              <p className="text-destructive">{previewError}</p>
            )}
            {previewBlobUrl && previewMimeType.startsWith('image/') && !previewLoading && (
              <Image
                src={previewBlobUrl}
                alt="文件预览"
                width={1200}
                height={800}
                unoptimized
                className="max-w-full max-h-[62vh] w-auto h-auto object-contain"
              />
            )}
            {previewBlobUrl && previewMimeType === 'application/pdf' && !previewLoading && (
              <iframe
                src={previewBlobUrl}
                className="w-full h-full rounded-(--radius-ui-card)"
                title="PDF 预览"
              />
            )}
            {previewBlobUrl && previewMimeType.startsWith('video/') && !previewLoading && (
              <div className="flex items-center justify-center w-full h-full bg-muted/20 rounded-(--radius-ui-card)">
                <video
                  controls
                  className="max-w-full max-h-[70vh] rounded-(--radius-ui-card)"
                  style={{ maxWidth: '100%' }}
                >
                  <source src={previewBlobUrl} type={previewMimeType} />
                  您的浏览器不支持视频播放
                </video>
              </div>
            )}
            {previewBlobUrl && previewMimeType.startsWith('audio/') && !previewLoading && (
              <div className="flex flex-col items-center justify-center p-8 bg-muted/20 rounded-(--radius-ui-card) gap-4 w-full">
                <Music className="h-12 w-12 text-muted-foreground/60" />
                <audio controls className="w-full max-w-md">
                  <source src={previewBlobUrl} type={previewMimeType} />
                  您的浏览器不支持音频播放
                </audio>
              </div>
            )}
            {(previewBlobUrl && !previewLoading && (previewMimeType.startsWith('text/') || TEXT_MIMES.has(previewMimeType))) && (
              <div className="bg-muted/20 rounded-(--radius-ui-card) overflow-auto w-full h-full">
                {previewTextLoading ? (
                  <div className="flex items-center justify-center py-12">
                    <RefreshCw className="h-6 w-6 animate-spin text-muted-foreground" />
                  </div>
                ) : previewTextContent !== null ? (
                  <pre className="p-4 text-sm font-mono whitespace-pre-wrap break-all">
                    <code>{previewTextContent}</code>
                  </pre>
                ) : (
                  <div className="flex flex-col items-center justify-center py-12 text-muted-foreground gap-3">
                    <FileCode className="h-12 w-12 opacity-40" />
                    <p className="text-sm">文件过大，无法在线预览</p>
                    <p className="text-xs">文件超过 5MB，请下载后查看</p>
                  </div>
                )}
              </div>
            )}
            {previewBlobUrl && !previewLoading && !previewMimeType.startsWith('image/') && previewMimeType !== 'application/pdf'
              && !previewMimeType.startsWith('video/') && !previewMimeType.startsWith('audio/')
              && !previewMimeType.startsWith('text/') && !TEXT_MIMES.has(previewMimeType) && (
              <p className="text-muted-foreground">该文件类型不支持预览</p>
            )}
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}
