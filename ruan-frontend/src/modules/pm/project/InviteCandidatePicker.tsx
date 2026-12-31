'use client'

import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { projectApi, type PmInviteCandidateVO } from './project.data'

interface InviteCandidatePickerProps {
  projectId: string
  onChange: (accountId: string, candidate?: PmInviteCandidateVO) => void
  disabled?: boolean
}

/**
 * 被邀请人搜索选择器：按姓名/登录名向后端搜索候选账户（invite-candidates），
 * 用户只看到并点选姓名，选中后向上回传账户 ID。
 */
export function InviteCandidatePicker({
  projectId,
  onChange,
  disabled = false,
}: InviteCandidatePickerProps) {
  const [keyword, setKeyword] = useState('')
  const [debounced, setDebounced] = useState('')
  const [selected, setSelected] = useState<PmInviteCandidateVO | null>(null)

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(keyword.trim()), 250)
    return () => clearTimeout(timer)
  }, [keyword])

  const candidates = useQuery({
    queryKey: ['pm', 'invite-candidates', projectId, debounced],
    queryFn: () => projectApi.searchInviteCandidates(projectId, debounced),
    enabled: Boolean(projectId) && debounced.length > 0 && !selected,
    staleTime: 30_000,
  })

  if (selected) {
    return (
      <div className="flex items-center gap-2 rounded-(--radius-ui-btn) border border-border px-3 py-2 text-sm">
        <div className="min-w-0 flex-1">
          <div className="truncate font-medium text-foreground">
            {selected.accountName || '未知成员'}
          </div>
          {selected.loginName && (
            <div className="truncate text-xs text-muted-foreground">{selected.loginName}</div>
          )}
        </div>
        <Button
          type="button"
          size="sm"
          variant="ghost"
          disabled={disabled}
          onClick={() => {
            setSelected(null)
            setKeyword('')
            setDebounced('')
            onChange('', undefined)
          }}
        >
          更换
        </Button>
      </div>
    )
  }

  const list = candidates.data?.data ?? []
  const showList = debounced.length > 0

  return (
    <div className="space-y-1.5">
      <Input
        aria-label="按姓名或登录名搜索被邀请人"
        placeholder="输入姓名或登录名搜索"
        value={keyword}
        onChange={(event) => setKeyword(event.target.value)}
        disabled={disabled}
      />
      {showList && (
        <div
          role="listbox"
          aria-label="候选人列表"
          className="max-h-44 overflow-y-auto rounded-(--radius-ui-btn) border border-border"
        >
          {candidates.isLoading ? (
            <div className="flex items-center gap-1.5 px-2.5 py-2 text-xs text-muted-foreground">
              <Loader2 className="size-3 animate-spin" />
              搜索中...
            </div>
          ) : candidates.error ? (
            <div className="px-2.5 py-2 text-xs text-destructive">搜索失败，请稍后重试</div>
          ) : list.length === 0 ? (
            <div className="px-2.5 py-2 text-xs text-muted-foreground">未找到匹配账户</div>
          ) : (
            list.map((candidate) => (
              <button
                key={candidate.accountId}
                type="button"
                role="option"
                aria-selected={false}
                className="flex w-full items-center gap-2 px-2.5 py-1.5 text-left text-sm hover:bg-muted"
                disabled={disabled}
                onClick={() => {
                  setSelected(candidate)
                  onChange(candidate.accountId, candidate)
                  setKeyword('')
                  setDebounced('')
                }}
              >
                <span className="truncate font-medium text-foreground">
                  {candidate.accountName || '未知成员'}
                </span>
                {candidate.loginName && (
                  <span className="truncate text-xs text-muted-foreground">
                    {candidate.loginName}
                  </span>
                )}
              </button>
            ))
          )}
        </div>
      )}
    </div>
  )
}
