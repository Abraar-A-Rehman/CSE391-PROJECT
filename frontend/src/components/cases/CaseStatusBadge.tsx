import type { CaseStatus } from '../../api/types'
import { caseStatusLabel } from '../../utils/format'

export function CaseStatusBadge({ status }: { status: CaseStatus }) {
  return <span className={`badge badge-case-${status.toLowerCase().replace('_', '-')}`}>{caseStatusLabel(status)}</span>
}

export function ArchivedBadge() {
  return <span className="badge badge-archived">Archived</span>
}
