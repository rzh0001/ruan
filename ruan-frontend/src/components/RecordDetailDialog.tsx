'use client'

import {
  Fragment,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from 'react'
import { XIcon } from 'lucide-react'
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { DictLabel } from '@/components/DictLabel'
import { cn } from '@/lib/utils'
import { DICT } from '@/lib/dictCodes'

export type DetailVariant = 'descriptions' | 'tabs'

export interface DetailField<T> {
  label: string
  key: string
  render?: (record: T) => ReactNode
  span?: 1 | 2
  mono?: boolean
  copyable?: boolean
}

export interface DetailTab<T> {
  key: string
  label: string
  fields?: DetailField<T>[]
  render?: (record: T) => ReactNode
  /** 切到该标签时才请求关联表数据，结果会缓存到弹窗关闭。 */
  load?: (record: T) => Promise<ReactNode>
}

interface RecordDetailDialogProps<T> {
  open: boolean
  onOpenChange: (open: boolean) => void
  title: string
  record: T | null
  /** 横幅标题旁展示的记录名称（账户登录名、角色名、部门名等）。 */
  recordName?: string
  fields?: DetailField<T>[]
  variant?: DetailVariant
  subtitle?: string
  icon?: ReactNode
  status?: ReactNode
  /** 顶部横幅（方案 E）模式，默认开启；关闭后保留原有紧凑头部与状态位置。 */
  banner?: boolean
  /** 横幅下方的 chips；非空时完全替代 status，避免状态 chip 重复。 */
  bannerMeta?: ReactNode[]
  tabs?: DetailTab<T>[]
  /** 打开弹窗时默认选中的标签；关闭或切换记录后重新生效，未传时默认第一个标签。 */
  initialTab?: string
  footer?: ReactNode
  /** 详情弹窗宽度，沿用通用 DialogContent 的宽度选项。 */
  width?: 'default' | '50%' | '60%' | '70%' | '80%' | '90%' | '95%' | 'full' | string
}

/**
 * 数据权限范围 / 状态标签统一委托给数据字典，消除散落各处的硬编码映射。
 * 各业务域应传对应字典：数据权限=DICT.DATA_SCOPE；状态按域取 STATUS_DICT。
 */
export function dataScopeLabel(value?: number | string | null): ReactNode {
  if (value === undefined || value === null || value === '') return <EmptyValue />
  return <DictLabel dictCode={DICT.DATA_SCOPE} value={value} mode="text" />
}

/** 默认使用通用启用状态字典；账户/角色等有专属字典的页面应直接传 dictCode。 */
export function statusBadge(
  value?: number | string | null,
  dictCode: string = DICT.ENABLE_STATUS,
): ReactNode {
  if (value === undefined || value === null || value === '') return <EmptyValue />
  return <DictLabel dictCode={dictCode} value={value} mode="badge" useTagColor={true} />
}

export function EmptyValue() {
  return <span className="text-muted-foreground/50">—</span>
}

function recordId<T>(record: T): string {
  const value = (record as unknown as Record<string, unknown>).id
  return value === undefined || value === null ? '' : String(value)
}

const NAME_KEYS = [
  'loginName',
  'roleName',
  'deptName',
  'positionName',
  'menuName',
  'configName',
  'dictName',
  'dictLabel',
  'name',
  'realName',
  'nickname',
] as const

function fallbackRecordName<T>(record: T | null): string {
  if (!record) return ''
  const source = record as unknown as Record<string, unknown>
  for (const key of NAME_KEYS) {
    const value = source[key]
    if (value === undefined || value === null) continue
    const text = String(value).trim()
    if (text) return text
  }
  return ''
}

function CopyableValue({ value, mono }: { value: string; mono?: boolean }) {
  const [copied, setCopied] = useState(false)
  const resetTimerRef = useRef<number | null>(null)

  useEffect(() => {
    return () => {
      if (resetTimerRef.current !== null) {
        window.clearTimeout(resetTimerRef.current)
      }
    }
  }, [])

  return (
    <span className="inline-flex min-w-0 items-center gap-2">
      <span
        className={cn(
          'min-w-0 truncate',
          mono && 'font-mono text-[12.5px] tracking-tight',
        )}
        title={value}
      >
        {value || <EmptyValue />}
      </span>
      {value && (
        <button
          type="button"
          className="shrink-0 rounded-(--radius-ui-sm) border border-border bg-background px-1.5 py-0.5 text-[11px] text-muted-foreground transition-colors hover:bg-muted"
          onClick={() => {
            if (!navigator.clipboard) return
            void navigator.clipboard.writeText(value).then(() => {
              setCopied(true)
              if (resetTimerRef.current !== null) window.clearTimeout(resetTimerRef.current)
              resetTimerRef.current = window.setTimeout(() => setCopied(false), 1500)
            })
          }}
        >
          {copied ? '已复制' : '复制'}
        </button>
      )}
    </span>
  )
}

function FieldValue<T>({ record, field }: { record: T; field: DetailField<T> }) {
  const raw = (record as unknown as Record<string, unknown>)[field.key]
  if (field.render) return <>{field.render(record)}</>
  if (raw === undefined || raw === null || raw === '') return <EmptyValue />
  const text = String(raw)
  if (field.copyable) return <CopyableValue value={text} mono={field.mono} />
  return (
    <span className={cn(field.mono && 'font-mono text-[12.5px] tracking-tight')}>
      {text}
    </span>
  )
}

/** 防御性过滤：即使配置或接口误带了敏感字段，也不在详情里渲染。 */
const SENSITIVE_FIELD_PATTERN = /password|pwdupdate/i

function DescriptionsBody<T>({
  record,
  fields,
}: {
  record: T
  fields: DetailField<T>[]
}) {
  return (
    <div className="grid grid-cols-[124px_minmax(0,1fr)_124px_minmax(0,1fr)] overflow-hidden rounded-(--radius-ui-btn) border text-sm">
      {fields
        .filter((field) => !SENSITIVE_FIELD_PATTERN.test(field.key))
        .map((field) => {
          const full = field.span === 2
          return (
            <Fragment key={field.key}>
              <div
                className={cn(
                  'min-w-0 border-b border-r bg-muted/40 px-3 py-2.5 text-xs text-muted-foreground [&:nth-last-child(2)]:border-b-0',
                  full && 'col-start-1',
                )}
              >
                {field.label}
              </div>
              <div
                className={cn(
                  'min-w-0 break-words border-b px-3 py-2.5 text-foreground [overflow-wrap:anywhere]',
                  full ? 'col-start-2 col-span-3' : 'border-r',
                  'last:border-b-0',
                )}
              >
                <FieldValue record={record} field={field} />
              </div>
            </Fragment>
          )
        })}
    </div>
  )
}

function LoadingBlock() {
  return (
    <div className="space-y-3 py-2" aria-label="加载中">
      <div className="h-4 w-2/5 animate-pulse rounded-(--radius-ui-sm) bg-muted" />
      <div className="h-4 w-4/5 animate-pulse rounded-(--radius-ui-sm) bg-muted" />
      <div className="h-4 w-3/5 animate-pulse rounded-(--radius-ui-sm) bg-muted" />
    </div>
  )
}

/**
 * 统一的只读详情弹窗。
 * - D（默认）：紧凑描述表，适合字段不多、无关联数据的实体。
 * - C：标签页，切到关联标签时才懒加载另一张表的数据。
 */
export function RecordDetailDialog<T>({
  open,
  onOpenChange,
  title,
  record,
  recordName,
  fields = [],
  variant = 'descriptions',
  subtitle,
  icon,
  status,
  banner = true,
  tabs,
  initialTab,
  footer,
  width = '60%',
}: RecordDetailDialogProps<T>) {
  const resolvedTabs: DetailTab<T>[] =
    tabs && tabs.length > 0
      ? tabs
      : [{ key: 'basic', label: '基本信息', fields }]
  const showTabs = variant === 'tabs' && resolvedTabs.length > 1

  const sectionPx = banner ? 'px-6' : 'px-5'

  const displayName = recordName ?? fallbackRecordName(record)

  const defaultTabKey = resolvedTabs.some((tab) => tab.key === initialTab)
    ? initialTab ?? ''
    : (resolvedTabs[0]?.key ?? '')
  const [activeKey, setActiveKey] = useState(defaultTabKey)
  const [cache, setCache] = useState<Record<string, ReactNode>>({})
  const [loading, setLoading] = useState<Record<string, boolean>>({})
  const [errors, setErrors] = useState<Record<string, string>>({})
  /** 在途请求的 key 集合：用 ref 去重，避免把 loading state 放进 effect 依赖造成的竞态。 */
  const inFlightRef = useRef<Set<string>>(new Set())

  const id = record ? recordId(record) : ''
  const firstTabKey = defaultTabKey
  const tabKeys = resolvedTabs.map((tab) => tab.key).join('|')

  useEffect(() => {
    let cancelled = false
    queueMicrotask(() => {
      if (cancelled) return
      inFlightRef.current.clear()
      setActiveKey(firstTabKey)
      setCache({})
      setLoading({})
      setErrors({})
    })
    return () => {
      cancelled = true
    }
  }, [open, id, tabKeys, firstTabKey])

  const activeTab = resolvedTabs.find((tab) => tab.key === activeKey)

  useEffect(() => {
    if (!showTabs || !open || !record || !activeTab?.load) return
    const key = activeTab.key
    const load = activeTab.load
    const inFlight = inFlightRef.current
    if (cache[key] !== undefined || inFlight.has(key) || errors[key]) return

    inFlight.add(key)
    let cancelled = false
    let settled = false
    queueMicrotask(() => {
      if (cancelled) return
      setLoading((prev) => ({ ...prev, [key]: true }))
      load(record)
        .then((node) => {
          if (!cancelled) setCache((prev) => ({ ...prev, [key]: node }))
        })
        .catch((error: unknown) => {
          if (!cancelled) {
            setErrors((prev) => ({
              ...prev,
              [key]: error instanceof Error ? error.message : String(error),
            }))
          }
        })
        .finally(() => {
          settled = true
          inFlight.delete(key)
          if (!cancelled) setLoading((prev) => ({ ...prev, [key]: false }))
        })
    })

    return () => {
      cancelled = true
      // 若请求尚未落地就被取消，释放 in-flight 标记，允许下次进入该 tab 重新加载。
      if (!settled) inFlight.delete(key)
    }
    // 依赖不含 loading：setLoading 引起的重渲染不再取消在途请求（H1 竞态根因）。
  }, [activeTab, cache, errors, open, record, showTabs])

  const header = (
    <DialogHeader className="space-y-0 text-left">
      <div className="flex items-center gap-3 pr-8">
        {icon && <div className="shrink-0">{icon}</div>}
        <div className="min-w-0">
          <DialogTitle className="text-base">{title}</DialogTitle>
          {subtitle && (
            <p className="mt-0.5 truncate text-xs text-muted-foreground">
              {subtitle}
            </p>
          )}
        </div>
        {status && <div className="ml-auto shrink-0">{status}</div>}
      </div>
    </DialogHeader>
  )

  const body = record ? (
    <DescriptionsBody record={record} fields={activeTab?.fields ?? fields} />
  ) : null

  const bannerBlock = banner ? (
    <div className="relative h-[82px] shrink-0 overflow-hidden bg-[linear-gradient(120deg,#1f2937_0%,#111827_58%,#0f766e_145%)]">
      <span
        aria-hidden="true"
        className="pointer-events-none absolute right-[150px] top-1/2 -translate-y-1/2 select-none text-[72px] font-extrabold leading-none tracking-[0.08em] text-white/[0.065]"
      >
        DETAIL
      </span>
      <DialogClose className="absolute right-4 top-4 z-30 flex size-8 items-center justify-center rounded-(--radius-ui-card) border border-white/30 bg-white/10 text-white/90 transition-colors hover:bg-white/20 hover:text-white focus:outline-none focus-visible:ring-2 focus-visible:ring-white/60 motion-reduce:transition-none">
        <XIcon className="size-4" />
        <span className="sr-only">关闭</span>
      </DialogClose>

      <div className="absolute inset-0 z-10 flex items-center gap-4 px-8 pr-24">
        <span
          aria-hidden="true"
          className="h-[44px] w-1 shrink-0 self-center rounded-full bg-[linear-gradient(180deg,#2dd4bf,#0f766e)] shadow-[0_0_12px_rgba(45,212,191,0.3)]"
        />
        <DialogTitle className="m-0 text-[28px] font-bold leading-none text-white">
          {title}
        </DialogTitle>
        {displayName && (
          <>
            <span aria-hidden="true" className="h-5 w-px shrink-0 bg-white/20" />
            <span className="truncate text-[18px] font-medium leading-none text-white/70">
              {displayName}
            </span>
          </>
        )}
      </div>
    </div>
  ) : null

  const tabsOrBody = showTabs ? (
    <>
      <div className={cn('shrink-0 flex gap-5 border-b', sectionPx)} role="tablist">
        {resolvedTabs.map((tab) => (
          <button
            key={tab.key}
            type="button"
            role="tab"
            aria-selected={tab.key === activeKey}
            onClick={() => setActiveKey(tab.key)}
            className={cn(
              '-mb-px border-b-2 py-2.5 text-sm transition-colors motion-reduce:transition-none',
              tab.key === activeKey
                ? 'border-foreground font-medium text-foreground'
                : 'border-transparent text-muted-foreground hover:text-foreground',
            )}
          >
            {tab.label}
          </button>
        ))}
      </div>
      <div
        className={cn(
          'min-h-0 flex-1 overflow-y-auto py-4',
          sectionPx,
        )}
      >
        {activeTab?.fields ? (
          body
        ) : cache[activeKey] !== undefined ? (
          cache[activeKey]
        ) : loading[activeKey] ? (
          <LoadingBlock />
        ) : errors[activeKey] ? (
          <div className="rounded-(--radius-ui-btn) border border-destructive/30 bg-destructive/5 px-3 py-6 text-center text-sm text-destructive">
            关联数据加载失败：{errors[activeKey]}
          </div>
        ) : null}
      </div>
    </>
  ) : (
    <div className={cn('min-h-0 flex-1 overflow-y-auto py-4', sectionPx)}>
      {body}
    </div>
  )

  const footerBlock = footer ? (
    <div
      className={cn('shrink-0 flex justify-end gap-2 border-t py-3', sectionPx)}
    >
      {footer}
    </div>
  ) : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent
        width={width}
        showCloseButton={!banner}
        contentClassName="flex min-h-0 flex-1 flex-col"
        className="h-[680px] max-h-[82vh] gap-0 overflow-hidden rounded-(--radius-ui-dialog) border-0 p-0 shadow-2xl"
      >
        {banner ? (
          <>
            {bannerBlock}
            {tabsOrBody}
            {footerBlock}
          </>
        ) : (
          <>
            <div className="shrink-0 border-b px-5 py-4">{header}</div>
            {tabsOrBody}
            {footerBlock}
          </>
        )}
      </DialogContent>
    </Dialog>
  )
}
