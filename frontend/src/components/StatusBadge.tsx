import type { ClientStatus } from '../api/types'
import { statusLabel } from '../utils/format'

export function StatusBadge({ status }: { status: ClientStatus }) {
  const s = status.toLowerCase()
  return (
    <span className={`badge badge-${s}`}>
      <span className={`dot dot-${s}`} aria-hidden="true" />
      {statusLabel(status)}
    </span>
  )
}
