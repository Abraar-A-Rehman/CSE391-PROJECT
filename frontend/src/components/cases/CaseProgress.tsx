import { CASE_STATUSES, type CaseStatus } from '../../api/types'
import { caseStatusLabel } from '../../utils/format'

/**
 * Shows where a case is in its workflow: a bar (percentage) and the four stages.
 * The same component is used on staff pages and in the client portal.
 */
export function CaseProgress({ status, progress, compact = false }: { status: CaseStatus; progress: number; compact?: boolean }) {
  const current = CASE_STATUSES.indexOf(status)
  return (
    <div className={`case-progress${compact ? ' case-progress-compact' : ''}`}>
      <div
        className="progress-bar"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={progress}
        aria-label={`Progress: ${caseStatusLabel(status)}, ${progress}%`}
      >
        <span style={{ width: `${progress}%` }} />
      </div>
      {!compact && (
        <ol className="progress-steps">
          {CASE_STATUSES.map((s, i) => (
            <li key={s} className={i < current ? 'step-done' : i === current ? 'step-current' : ''}>
              {caseStatusLabel(s)}
            </li>
          ))}
        </ol>
      )}
    </div>
  )
}
