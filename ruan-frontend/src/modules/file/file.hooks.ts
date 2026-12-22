'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { fileApi, userFileApi, fileConfigApi, fileShareApi } from './file.api'
import type {
  FileQuery, FileConfigQuery, FileConfigCreate, FileConfigUpdate,
  FolderCreate, FileMoveRequest, ShareCreateRequest,
} from './file.types'

// ==================== 文件 hooks ====================

export function useFilePage(params: FileQuery) {
  return useQuery({
    queryKey: ['files', 'page', params],
    queryFn: () => fileApi.getPage(params),
  })
}

export function useFileInfo(id: string | null) {
  return useQuery({
    queryKey: ['files', id],
    queryFn: () => fileApi.getById(id!),
    enabled: !!id,
  })
}

export function useDeleteFile() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileApi.delete(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['files'] }),
  })
}

// ==================== 用户文件 hooks ====================

export function useUserFilePage(params: { pageNum?: number; pageSize?: number; folderId?: string; fileName?: string; isFavorite?: boolean }) {
  return useQuery({
    queryKey: ['userFiles', params],
    queryFn: () => userFileApi.getPage(params),
  })
}

export function useFolderList() {
  return useQuery({
    queryKey: ['file-folders'],
    queryFn: () => userFileApi.listFolders(),
  })
}

export function useCreateFolder() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: FolderCreate) => userFileApi.createFolder(data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['file-folders'] }),
  })
}

export function useRenameFile() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ userFileId, name }: { userFileId: string; name: string }) =>
      userFileApi.rename(userFileId, name),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['userFiles'] }),
  })
}

export function useMoveFile() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: FileMoveRequest) => userFileApi.move(data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['userFiles'] }),
  })
}

export function useToggleFavorite() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (userFileId: string) => userFileApi.toggleFavorite(userFileId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['userFiles'] }),
  })
}

export function useRemoveUserFile() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (userFileId: string) => userFileApi.removeUserFile(userFileId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['userFiles'] }),
  })
}

// ==================== 分享 hooks ====================

export function useShareList(params: { pageNum?: number; pageSize?: number }) {
  return useQuery({
    queryKey: ['file-shares', params],
    queryFn: () => fileShareApi.getPage(params),
  })
}

export function useCreateShare() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: ShareCreateRequest) => fileShareApi.create(data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['file-shares'] }),
  })
}

export function useRevokeShare() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (shareId: string) => fileShareApi.revoke(shareId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['file-shares'] }),
  })
}

// ==================== 存储配置 hooks ====================

export function useFileConfigPage(params: FileConfigQuery) {
  return useQuery({
    queryKey: ['file-configs', params],
    queryFn: () => fileConfigApi.getPage(params),
  })
}

export function useCreateFileConfig() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: FileConfigCreate) => fileConfigApi.create(data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['file-configs'] }),
  })
}

export function useUpdateFileConfig() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: FileConfigUpdate) => fileConfigApi.update(data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['file-configs'] }),
  })
}

export function useDeleteFileConfig() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileConfigApi.delete(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['file-configs'] }),
  })
}
