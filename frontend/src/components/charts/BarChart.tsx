import { useState } from 'react'

export interface Bar {
  label: string
  /** Longer text for the tooltip. */
  detail: string
  value: number
}

const W = 520
const H = 190
const PAD = { top: 18, right: 8, bottom: 24, left: 28 }

/** Single-series column chart with a hover tooltip. Bars grow in when first shown. */
export function BarChart({ bars, ariaLabel }: { bars: Bar[]; ariaLabel: string }) {
  const [hover, setHover] = useState<number | null>(null)
  const max = Math.max(1, ...bars.map((b) => b.value))
  const niceMax = max <= 4 ? max : Math.ceil(max / 4) * 4
  const ticks = niceMax <= 4 ? Array.from({ length: niceMax + 1 }, (_, i) => i) : [0, niceMax / 4, niceMax / 2, (3 * niceMax) / 4, niceMax]
  const plotW = W - PAD.left - PAD.right
  const plotH = H - PAD.top - PAD.bottom
  const slot = plotW / bars.length
  const barW = Math.min(36, slot - 8)
  const y = (v: number) => PAD.top + plotH - (v / niceMax) * plotH
  const h = hover === null ? null : bars[hover]

  return (
    <div className="bar-chart">
      <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={ariaLabel} onMouseLeave={() => setHover(null)}>
        {ticks.map((t) => (
          <g key={t}>
            <line className="grid-line" x1={PAD.left} x2={W - PAD.right} y1={y(t)} y2={y(t)} />
            <text className="axis-label" x={PAD.left - 6} y={y(t) + 4} textAnchor="end">
              {t}
            </text>
          </g>
        ))}
        {bars.map((b, i) => {
          const x = PAD.left + i * slot + (slot - barW) / 2
          const top = y(b.value)
          const height = Math.max(0, PAD.top + plotH - top)
          const r = Math.min(4, height / 2, barW / 2)
          // Rounded top corners only; the bottom stays square on the baseline.
          const path = height > 0
            ? `M${x},${top + height} V${top + r} Q${x},${top} ${x + r},${top} H${x + barW - r} Q${x + barW},${top} ${x + barW},${top + r} V${top + height} Z`
            : ''
          return (
            <g key={b.label}>
              {path && <path d={path} className={`bar bar-grow${hover !== null && hover !== i ? ' bar-dim' : ''}`} style={{ animationDelay: `${i * 40}ms` }} />}
              {b.value > 0 && hover === null && i === bars.length - 1 && (
                <text className="bar-value" x={x + barW / 2} y={top - 5} textAnchor="middle">
                  {b.value}
                </text>
              )}
              <text className="axis-label" x={x + barW / 2} y={H - 6} textAnchor="middle">
                {b.label}
              </text>
              <rect className="bar-hit" x={PAD.left + i * slot} y={PAD.top} width={slot} height={plotH} onMouseEnter={() => setHover(i)} />
            </g>
          )
        })}
      </svg>
      {h && hover !== null && (
        <div
          className="chart-tooltip"
          style={{ left: `${((PAD.left + hover * slot + slot / 2) / W) * 100}%`, top: `${(Math.max(y(h.value), PAD.top) / H) * 100}%` }}
        >
          <strong>{h.value}</strong> new · {h.detail}
        </div>
      )}
      <table className="sr-only">
        <caption>{ariaLabel}</caption>
        <tbody>
          {bars.map((b) => (
            <tr key={b.label}>
              <th scope="row">{b.detail}</th>
              <td>{b.value}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
