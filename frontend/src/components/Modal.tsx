import { useEffect, useId, useRef, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { Icon } from './Icon'

const FOCUSABLE = 'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

/**
 * Shared behaviour for dialogs: closes on Escape or a click on the backdrop,
 * keeps keyboard focus inside, stops the page behind from scrolling,
 * and gives focus back to the element that opened it.
 */
function useDialog(onClose: () => void) {
  const panel = useRef<HTMLDivElement>(null)
  const closeRef = useRef(onClose)
  useEffect(() => {
    closeRef.current = onClose
  })

  useEffect(() => {
    const opener = document.activeElement as HTMLElement | null
    const overflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const first = panel.current?.querySelector<HTMLElement>('[data-autofocus]') ?? panel.current?.querySelector<HTMLElement>(FOCUSABLE)
    first?.focus()

    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.stopPropagation()
        closeRef.current()
      } else if (e.key === 'Tab' && panel.current) {
        const items = Array.from(panel.current.querySelectorAll<HTMLElement>(FOCUSABLE))
        if (items.length === 0) return
        const firstItem = items[0]
        const lastItem = items[items.length - 1]
        if (e.shiftKey && document.activeElement === firstItem) {
          e.preventDefault()
          lastItem.focus()
        } else if (!e.shiftKey && document.activeElement === lastItem) {
          e.preventDefault()
          firstItem.focus()
        }
      }
    }
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('keydown', onKey)
      document.body.style.overflow = overflow
      opener?.focus?.()
    }
  }, [])

  return panel
}

interface ModalProps {
  title: string
  onClose: () => void
  children: ReactNode
  icon?: ReactNode
}

export function Modal({ title, onClose, children, icon }: ModalProps) {
  const panel = useDialog(onClose)
  const titleId = useId()
  return createPortal(
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div ref={panel} className="modal" role="dialog" aria-modal="true" aria-labelledby={titleId}>
        {icon}
        <h2 id={titleId}>{title}</h2>
        {children}
      </div>
    </div>,
    document.body,
  )
}

interface ConfirmDialogProps {
  title: string
  message?: ReactNode
  confirmText: string
  danger?: boolean
  onConfirm: () => void
  onCancel: () => void
}

/** A styled replacement for window.confirm(). */
export function ConfirmDialog({ title, message, confirmText, danger = true, onConfirm, onCancel }: ConfirmDialogProps) {
  return (
    <Modal
      title={title}
      onClose={onCancel}
      icon={
        danger ? (
          <div className="modal-icon">
            <Icon name="trash" />
          </div>
        ) : undefined
      }
    >
      {message && <p className="muted">{message}</p>}
      <div className="modal-actions">
        <button type="button" className="btn" onClick={onCancel} data-autofocus>
          Cancel
        </button>
        <button type="button" className={danger ? 'btn btn-danger-solid' : 'btn btn-primary'} onClick={onConfirm}>
          {confirmText}
        </button>
      </div>
    </Modal>
  )
}

interface DrawerProps {
  label: string
  onClose: () => void
  header: ReactNode
  children: ReactNode
  footer?: ReactNode
}

/** A panel that slides in from the right, used for the client quick view. */
export function Drawer({ label, onClose, header, children, footer }: DrawerProps) {
  const panel = useDialog(onClose)
  return createPortal(
    <div className="overlay overlay-side" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div ref={panel} className="drawer" role="dialog" aria-modal="true" aria-label={label}>
        <div className="drawer-header">
          <div style={{ flex: 1, minWidth: 0 }}>{header}</div>
          <button type="button" className="icon-btn" aria-label="Close panel" onClick={onClose}>
            <Icon name="close" />
          </button>
        </div>
        <div className="drawer-body">{children}</div>
        {footer && <div className="drawer-footer">{footer}</div>}
      </div>
    </div>,
    document.body,
  )
}
