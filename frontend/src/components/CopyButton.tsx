import { useState } from 'react'
import { Icon } from './Icon'
import { useToast } from './Toast'

/** Copies a value (email, phone) to the clipboard and confirms with a toast. */
export function CopyButton({ value, label }: { value: string; label: string }) {
  const toast = useToast()
  const [done, setDone] = useState(false)
  return (
    <button
      type="button"
      className="copy-btn"
      aria-label={`Copy ${label}`}
      title={`Copy ${label}`}
      onClick={async () => {
        try {
          await navigator.clipboard.writeText(value)
          setDone(true)
          toast.info(`${label[0].toUpperCase()}${label.slice(1)} copied`)
          setTimeout(() => setDone(false), 1500)
        } catch {
          toast.error('Could not copy. Your browser blocked clipboard access.')
        }
      }}
    >
      <Icon name={done ? 'check' : 'copy'} size={14} />
    </button>
  )
}
