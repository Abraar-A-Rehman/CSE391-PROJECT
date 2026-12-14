import type { ReactNode } from 'react'
import type { ApiError } from '../api/http'

export function Spinner({ label = 'Loading…' }: { label?: string }) {
  return (
    <div className="spinner" role="status" aria-live="polite">
      <span className="spinner-dot" aria-hidden="true" />
      {label}
    </div>
  )
}

export function ErrorBanner({ error, onRetry }: { error: ApiError | null; onRetry?: () => void }) {
  if (!error) return null
  return (
    <div className="alert alert-error" role="alert">
      <span>{error.message}</span>
      {onRetry && (
        <button type="button" className="btn btn-small" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  )
}

export function SuccessBanner({ message }: { message: string | null }) {
  if (!message) return null
  return (
    <div className="alert alert-success" role="status">
      {message}
    </div>
  )
}

/** A small friendly illustration for empty lists. */
function EmptyIllustration() {
  return (
    <svg width="120" height="88" viewBox="0 0 120 88" fill="none" aria-hidden="true">
      <rect x="18" y="14" width="84" height="62" rx="10" fill="var(--surface-2)" stroke="var(--border)" strokeWidth="2" />
      <rect x="30" y="28" width="38" height="6" rx="3" fill="var(--border)" />
      <rect x="30" y="42" width="60" height="6" rx="3" fill="var(--border)" />
      <rect x="30" y="56" width="48" height="6" rx="3" fill="var(--border)" />
      <circle cx="92" cy="22" r="14" fill="var(--primary-soft)" stroke="var(--primary)" strokeWidth="2" />
      <path d="M86 22h12M92 16v12" stroke="var(--primary)" strokeWidth="2.5" strokeLinecap="round" />
    </svg>
  )
}

export function EmptyState({ title, children, illustration = true }: { title: string; children?: ReactNode; illustration?: boolean }) {
  return (
    <div className="empty">
      {illustration && <EmptyIllustration />}
      <p className="empty-title">{title}</p>
      {children}
    </div>
  )
}
