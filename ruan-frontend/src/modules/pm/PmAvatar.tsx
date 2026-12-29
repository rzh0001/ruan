'use client'

import { pmHashColor, pmInitial } from '@/modules/pm/pm.shared'

/** PM 轻量头像：无头像图片时用名称首字 + 稳定底色占位 */
export function PmAvatar({
  name,
  seed,
  size = 20,
  className = '',
}: {
  name?: string | null
  seed?: string | null
  size?: number
  className?: string
}) {
  const background = pmHashColor(seed ?? name)
  return (
    <span
      className={`inline-grid shrink-0 place-items-center rounded-full font-bold text-white ${className}`}
      style={{
        width: size,
        height: size,
        fontSize: Math.max(9, Math.round(size * 0.45)),
        backgroundColor: background,
      }}
      aria-hidden="true"
    >
      {pmInitial(name)}
    </span>
  )
}
