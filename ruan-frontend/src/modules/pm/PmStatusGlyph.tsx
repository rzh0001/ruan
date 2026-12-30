'use client'

/**
 * 任务状态图形标记：颜色与语义分类均来自后端状态字典，不在前端硬编码状态名/颜色。
 * - todo：虚线空心圆
 * - active：实线圆 + 半填充（进行中）
 * - done：实线圆 + 全填充
 */
export function PmStatusGlyph({
  color,
  category,
  size = 13,
}: {
  color?: string | null
  category?: string | null
  size?: number
}) {
  const tone = color || 'currentColor'
  const isTodo = category === 'todo'
  const isDone = category === 'done'
  const isActive = category === 'active'
  return (
    <span
      className="inline-block shrink-0 rounded-full"
      style={{
        width: size,
        height: size,
        border: `2px ${isTodo ? 'dashed' : 'solid'} ${tone}`,
        background: isDone
          ? tone
          : isActive
            ? `conic-gradient(${tone} 50%, transparent 0)`
            : 'transparent',
      }}
      aria-hidden="true"
    />
  )
}
