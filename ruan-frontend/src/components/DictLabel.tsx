'use client'

import React from 'react'
import { Badge } from '@/components/ui/badge'
import { useDictDataMap } from '@/hooks/useDictData'
import type { DictCode } from '@/lib/dictCodes'

/**
 * 字典标签显示组件
 * 根据字典标识和值显示对应的标签。
 * dictCode 优先传 DICT 常量（带类型提示），同时兼容任意后端字典编码字符串。
 */

interface DictLabelProps {
  /** 字典标识（优先使用 DICT 常量） */
  dictCode: DictCode | (string & {})
  /** 字典值 */
  value: string | number | undefined | null
  /** 显示模式 */
  mode?: 'text' | 'badge'
  /** 自定义样式类名 */
  className?: string
  /** 加载时显示的文本 */
  loadingText?: string
  /** 未找到时显示的文本 */
  fallbackText?: string
  /** 是否使用标签颜色 */
  useTagColor?: boolean
}

export function DictLabel({
  dictCode,
  value,
  mode = 'text',
  className,
  loadingText = '加载中...',
  fallbackText = '-',
  useTagColor = false
}: DictLabelProps) {
  const { loading, getLabel, getTagColor } = useDictDataMap(dictCode)

  // 如果正在加载
  if (loading) {
    return <span className={className}>{loadingText}</span>
  }

  // 获取标签文本
  const label = getLabel(value)

  // 如果没有找到对应的字典项，显示原值或fallback
  if (label === String(value) && value !== undefined && value !== null && value !== '') {
    const displayText = fallbackText === '-' ? String(value) : fallbackText
    return <span className={className}>{displayText}</span>
  }

  // 字典 tagColor 是配色的唯一来源（由 V10/V11/V12 种子维护）
  const tagColor = useTagColor ? getTagColor(value) : undefined

  // 文本模式
  if (mode === 'text') {
    return (
      <span
        className={className}
        style={tagColor ? { color: tagColor } : undefined}
      >
        {label}
      </span>
    )
  }

  // 徽章模式：用字典 tagColor 做淡底色 + 同色文字，避免纯色底白字在浅色主题下发灰。
  if (mode === 'badge') {
    const badgeStyle = tagColor
      ? { backgroundColor: `${tagColor}1A`, color: tagColor, borderColor: `${tagColor}55` }
      : undefined

    return (
      <Badge
        variant="secondary"
        className={className}
        style={badgeStyle}
      >
        {label}
      </Badge>
    )
  }

  return <span className={className}>{label}</span>
}

/**
 * 多值字典标签显示组件
 * 用于显示多个字典值对应的标签
 */
interface DictMultiLabelProps extends Omit<DictLabelProps, 'value'> {
  /** 字典值数组 */
  values: (string | number)[]
  /** 分隔符 */
  separator?: string
  /** 最大显示数量 */
  maxCount?: number
  /** 超出时的显示文本 */
  moreText?: string
}

export function DictMultiLabel({
  dictCode,
  values,
  mode = 'text',
  className,
  separator = ', ',
  maxCount = 3,
  moreText = '等',
  useTagColor = false
}: DictMultiLabelProps) {
  const { getLabel, loading } = useDictDataMap(dictCode)
  
  if (loading) {
    return <span className={className}>加载中...</span>
  }
  
  if (!values || values.length === 0) {
    return <span className={className}>-</span>
  }
  
  const labels = values.map(value => getLabel(value)).filter(Boolean)
  
  if (labels.length === 0) {
    return <span className={className}>-</span>
  }
  
  // 如果是徽章模式，每个标签单独显示
  if (mode === 'badge') {
    const displayLabels = labels.slice(0, maxCount)
    const hasMore = labels.length > maxCount
    
    return (
      <div className={`flex flex-wrap gap-1 ${className}`}>
        {displayLabels.map((label, index) => (
          <DictLabel
            key={index}
            dictCode={dictCode}
            value={values[index]}
            mode="badge"
            useTagColor={useTagColor}
          />
        ))}
        {hasMore && (
          <Badge variant="outline">
            +{labels.length - maxCount} {moreText}
          </Badge>
        )}
      </div>
    )
  }
  
  // 文本模式
  const displayLabels = labels.slice(0, maxCount)
  const hasMore = labels.length > maxCount
  
  let displayText = displayLabels.join(separator)
  if (hasMore) {
    displayText += ` ${moreText} ${labels.length - maxCount} 项`
  }
  
  return <span className={className}>{displayText}</span>
}

/**
 * 状态字典标签组件
 * 专门用于显示状态类型的字典，带有预设的颜色样式
 */
interface StatusDictLabelProps extends Omit<DictLabelProps, 'mode' | 'useTagColor' | 'dictCode' | 'value'> {
  /** 状态值 */
  status: number | string | undefined | null
  /** 状态字典标识（优先使用 STATUS_DICT / DICT 常量） */
  statusDictCode: DictCode | (string & {})
}

export function StatusDictLabel({
  status,
  statusDictCode,
  className,
  ...props
}: StatusDictLabelProps) {
  return (
    <DictLabel
      dictCode={statusDictCode}
      value={status}
      mode="badge"
      useTagColor={true}
      className={className}
      {...props}
    />
  )
}