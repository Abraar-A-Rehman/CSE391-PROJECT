import { useState, type ReactNode } from 'react'
import { ConfirmDialog } from './Modal'

interface Props {
  label: ReactNode
  /** The question shown as the dialog title. */
  confirmLabel?: string
  /** Extra explanation under the title. */
  description?: ReactNode
  /** Text on the dialog's confirm button. Defaults to the button label when that is plain text. */
  confirmText?: string
  onConfirm: () => void
  disabled?: boolean
  className?: string
  ariaLabel?: string
}

/** A button that asks for confirmation in a modal dialog before doing something destructive. */
export function ConfirmButton({ label, confirmLabel = 'Are you sure?', description, confirmText, onConfirm, disabled, className, ariaLabel }: Props) {
  const [asking, setAsking] = useState(false)
  return (
    <>
      <button type="button" className={className ?? 'btn btn-danger'} disabled={disabled} aria-label={ariaLabel} onClick={() => setAsking(true)}>
        {label}
      </button>
      {asking && (
        <ConfirmDialog
          title={confirmLabel}
          message={description}
          confirmText={confirmText ?? (typeof label === 'string' ? label : 'Confirm')}
          onCancel={() => setAsking(false)}
          onConfirm={() => {
            setAsking(false)
            onConfirm()
          }}
        />
      )}
    </>
  )
}
