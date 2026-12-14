import type { CaseEventType } from '../../api/types'
import { formatDateTime } from '../../utils/format'

interface TimelineEvent {
  id: number
  type: CaseEventType
  actorName: string
  details: string | null
  createdAt: string
  /** Only on staff pages. */
  visibleToClient?: boolean
}

const TYPE_LABELS: Record<CaseEventType, string> = {
  CREATED: 'Opened',
  UPDATED: 'Edited',
  STATUS_CHANGED: 'Progress',
  ASSIGNED: 'Assignment',
  NOTE: 'Note',
  ARCHIVED: 'Archived',
  RESTORED: 'Restored',
}

/** The case history, newest first. Shows who did what and when. */
export function CaseTimeline({ events, showVisibility = false }: { events: TimelineEvent[]; showVisibility?: boolean }) {
  return (
    <ol className="timeline">
      {events.map((e) => (
        <li key={e.id} className={`timeline-item case-event case-event-${e.type.toLowerCase()}`}>
          <div className="timeline-meta">
            <span className="event-type">{TYPE_LABELS[e.type]}</span>
            <strong>{e.actorName}</strong>
            <time dateTime={e.createdAt}>{formatDateTime(e.createdAt)}</time>
            {showVisibility && (
              <span className={`visibility ${e.visibleToClient ? 'visibility-client' : 'visibility-internal'}`}>
                {e.visibleToClient ? 'Visible to client' : 'Internal'}
              </span>
            )}
          </div>
          {e.details && <p className="pre">{e.details}</p>}
        </li>
      ))}
    </ol>
  )
}
