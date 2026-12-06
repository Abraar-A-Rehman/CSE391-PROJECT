import { useState } from 'react'

interface Props {
  label: string
  confirmLabel?: string
  onConfirm: () => void
  disabled?: boolean
  className?: string
}

/** A two-step button ("Delete" → "Confirm delete? Yes / No") instead of a blocking browser dialog. */
export function ConfirmButton({ label, confirmLabel = 'Are you sure?', onConfirm, disabled, className }: Props) {
  const [asking, setAsking] = useState(false)
  if (!asking) {
    return (
      <button type="button" className={className ?? 'btn btn-danger'} disabled={disabled} onClick={() => setAsking(true)}>
        {label}
      </button>
    )
  }
  return (
    <span className="confirm">
      <span>{confirmLabel}</span>
      <button
        type="button"
        className="btn btn-danger btn-small"
        disabled={disabled}
        onClick={() => {
          setAsking(false)
          onConfirm()
        }}
      >
        Yes
      </button>
      <button type="button" className="btn btn-small" onClick={() => setAsking(false)}>
        No
      </button>
    </span>
  )
}
