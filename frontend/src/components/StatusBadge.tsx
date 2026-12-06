import type { ClientStatus } from '../api/types'
import { statusLabel } from '../utils/format'

export function StatusBadge({ status }: { status: ClientStatus }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{statusLabel(status)}</span>
}
