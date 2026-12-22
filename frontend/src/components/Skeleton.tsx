import type { CSSProperties } from 'react'

export function Skeleton({ width = '100%', height, style }: { width?: string | number; height?: string | number; style?: CSSProperties }) {
  return <span className="skeleton" aria-hidden="true" style={{ width, height, ...style }} />
}

/** Placeholder rows shown while a table loads for the first time. */
export function SkeletonRows({ rows = 6, columns }: { rows?: number; columns: (string | undefined)[] }) {
  return (
    <>
      {Array.from({ length: rows }, (_, r) => (
        <tr key={r} aria-hidden="true">
          {columns.map((cls, c) => (
            <td key={c} className={cls}>
              <Skeleton width={`${50 + ((r * 7 + c * 13) % 40)}%`} />
            </td>
          ))}
        </tr>
      ))}
    </>
  )
}
