import type { AuditAction, CaseStatus, ClientStatus, Role } from '../api/types'

const dateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })
const dateOnly = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })

/** Shows server UTC timestamps in the viewer's local time zone. */
export function formatDateTime(iso: string): string {
  return dateTime.format(new Date(iso))
}

export function formatDate(iso: string): string {
  return dateOnly.format(new Date(iso))
}

export function statusLabel(s: ClientStatus): string {
  return { LEAD: 'Lead', ACTIVE: 'Active', INACTIVE: 'Inactive' }[s]
}

export function roleLabel(r: Role): string {
  return { ADMIN: 'Admin', MEMBER: 'Member', CLIENT: 'Client portal' }[r]
}

export function actionLabel(a: AuditAction): string {
  return {
    CLIENT_CREATED: 'Created client',
    CLIENT_UPDATED: 'Updated client',
    CLIENT_DELETED: 'Deleted client',
    CLIENT_ARCHIVED: 'Archived client',
    CLIENT_RESTORED: 'Restored client',
    CASE_CREATED: 'Opened case',
    CASE_UPDATED: 'Updated case',
    CASE_ARCHIVED: 'Archived case',
    CASE_RESTORED: 'Restored case',
  }[a]
}

export function caseStatusLabel(s: CaseStatus): string {
  return { OPEN: 'Open', IN_PROGRESS: 'In progress', AWAITING_CLIENT: 'Awaiting client', COMPLETED: 'Completed' }[s]
}

/** A date-only value from the API ("2026-06-30"), shown without time-zone shifting. */
export function formatDay(day: string): string {
  const [y, m, d] = day.split('-').map(Number)
  return dateOnly.format(new Date(y, m - 1, d))
}

/** Rough, friendly device name from a User-Agent string. */
export function deviceLabel(ua: string | null): string {
  if (!ua) return 'Unknown device'
  const browser = /Edg\//.test(ua) ? 'Edge' : /Chrome\//.test(ua) ? 'Chrome' : /Firefox\//.test(ua) ? 'Firefox' : /Safari\//.test(ua) ? 'Safari' : 'Browser'
  const os = /Windows/.test(ua) ? 'Windows' : /Android/.test(ua) ? 'Android' : /iPhone|iPad/.test(ua) ? 'iOS' : /Mac OS X/.test(ua) ? 'macOS' : /Linux/.test(ua) ? 'Linux' : 'Unknown OS'
  return `${browser} on ${os}`
}

const relative = new Intl.RelativeTimeFormat(undefined, { numeric: 'auto' })
const UNITS: [Intl.RelativeTimeFormatUnit, number][] = [
  ['year', 365 * 24 * 3600],
  ['month', 30 * 24 * 3600],
  ['week', 7 * 24 * 3600],
  ['day', 24 * 3600],
  ['hour', 3600],
  ['minute', 60],
]

/** "3 hours ago", "yesterday", "just now". */
export function timeAgo(iso: string, now: number = Date.now()): string {
  const seconds = Math.round((new Date(iso).getTime() - now) / 1000)
  for (const [unit, size] of UNITS) {
    if (Math.abs(seconds) >= size) return relative.format(Math.round(seconds / size), unit)
  }
  return 'just now'
}

/** "Good morning" / "Good afternoon" / "Good evening" for the viewer's local time. */
export function greeting(date: Date = new Date()): string {
  const h = date.getHours()
  return h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening'
}
