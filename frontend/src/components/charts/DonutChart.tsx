import { useState } from 'react'
import { Link } from 'react-router'

export interface DonutSlice {
  key: string
  label: string
  value: number
  /** CSS colour, e.g. var(--series-lead). */
  color: string
  href: string
}

const SIZE = 168
const STROKE = 22
const R = (SIZE - STROKE) / 2
const C = 2 * Math.PI * R
const GAP = 2 // px of surface between segments

/** Donut chart with a clickable legend (counts and percentages are always visible as text). */
export function DonutChart({ slices, centerLabel }: { slices: DonutSlice[]; centerLabel: string }) {
  const [hover, setHover] = useState<string | null>(null)
  const total = slices.reduce((s, x) => s + x.value, 0)
  const nonZero = slices.filter((s) => s.value > 0).length
  // Start position of each slice along the circle.
  const offsets = slices.map((_, i) => slices.slice(0, i).reduce((sum, x) => sum + (total ? (x.value / total) * C : 0), 0))
  const hovered = slices.find((s) => s.key === hover)

  return (
    <div className="donut-wrap">
      <svg className="donut" width={SIZE} height={SIZE} viewBox={`0 0 ${SIZE} ${SIZE}`} role="img" aria-label={`${centerLabel}: ${slices.map((s) => `${s.label} ${s.value}`).join(', ')}`}>
        <circle cx={SIZE / 2} cy={SIZE / 2} r={R} fill="none" stroke="var(--surface-hover)" strokeWidth={STROKE} />
        {total > 0 &&
          slices.map((s, i) => {
            const len = (s.value / total) * C
            const visible = nonZero > 1 ? Math.max(0, len - GAP) : len
            const el = (
              <circle
                key={s.key}
                cx={SIZE / 2}
                cy={SIZE / 2}
                r={R}
                fill="none"
                stroke={s.color}
                strokeWidth={hover === s.key ? STROKE + 4 : STROKE}
                strokeDasharray={`${visible} ${C - visible}`}
                strokeDashoffset={-offsets[i]}
                transform={`rotate(-90 ${SIZE / 2} ${SIZE / 2})`}
                opacity={hover && hover !== s.key ? 0.45 : 1}
                onMouseEnter={() => setHover(s.key)}
                onMouseLeave={() => setHover(null)}
              >
                <title>{`${s.label}: ${s.value}`}</title>
              </circle>
            )
            return el
          })}
        <text x="50%" y="48%" textAnchor="middle" className="donut-center">
          {hovered ? hovered.value : total}
        </text>
        <text x="50%" y="62%" textAnchor="middle" className="donut-center-sub">
          {hovered ? hovered.label : centerLabel}
        </text>
      </svg>
      <ul className="legend">
        {slices.map((s) => (
          <li key={s.key}>
            <Link to={s.href} data-hover={hover === s.key} onMouseEnter={() => setHover(s.key)} onMouseLeave={() => setHover(null)} onFocus={() => setHover(s.key)} onBlur={() => setHover(null)}>
              <span className="dot" style={{ background: s.color, width: 10, height: 10 }} aria-hidden="true" />
              {s.label}
              <span className="legend-value">{s.value}</span>
              <span className="legend-pct">{total ? Math.round((s.value / total) * 100) : 0}%</span>
            </Link>
          </li>
        ))}
      </ul>
    </div>
  )
}
