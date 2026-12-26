import { useEffect, useRef } from 'react'

/**
 * Global keyboard shortcuts. Keys are plain characters ("/", "n", "?") or a
 * two-key sequence written "g d" (press g, then d within a second).
 * Shortcuts are ignored while the user is typing in a field or a dialog is open.
 */
export function useHotkeys(bindings: Record<string, () => void>) {
  const ref = useRef(bindings)
  useEffect(() => {
    ref.current = bindings
  })

  useEffect(() => {
    let pending: string | null = null
    let timer: ReturnType<typeof setTimeout> | undefined

    const onKey = (e: KeyboardEvent) => {
      if (e.ctrlKey || e.metaKey || e.altKey || e.defaultPrevented) return
      const target = e.target as HTMLElement | null
      if (target && (target.isContentEditable || /^(INPUT|TEXTAREA|SELECT)$/.test(target.tagName))) return
      if (document.querySelector('[aria-modal="true"]')) return

      const key = e.key.length === 1 ? e.key.toLowerCase() : e.key
      const combo = pending ? `${pending} ${key}` : key
      const action = ref.current[combo] ?? (e.key === '?' ? ref.current['?'] : undefined)
      if (action) {
        e.preventDefault()
        pending = null
        action()
        return
      }
      const startsSequence = Object.keys(ref.current).some((k) => k.startsWith(`${key} `))
      pending = startsSequence ? key : null
      clearTimeout(timer)
      if (pending) timer = setTimeout(() => (pending = null), 1000)
    }
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('keydown', onKey)
      clearTimeout(timer)
    }
  }, [])
}
