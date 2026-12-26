import { useState, type KeyboardEvent } from 'react'

interface Props {
  id: string
  value: string[]
  onChange: (tags: string[]) => void
  /** Existing tags in the firm, offered as you type. */
  suggestions?: string[]
}

/** Type a tag and press Enter or comma to add it. Matching existing tags are suggested; use the arrow keys to pick one. */
export function TagInput({ id, value, onChange, suggestions = [] }: Props) {
  const [draft, setDraft] = useState('')
  const [active, setActive] = useState(0)
  const [open, setOpen] = useState(false)

  const needle = draft.trim().toLowerCase()
  const matches = needle ? suggestions.filter((s) => s.includes(needle) && !value.includes(s)).slice(0, 6) : []
  const showList = open && matches.length > 0

  const add = (raw: string = draft) => {
    const tag = raw.trim().toLowerCase()
    if (tag && !value.includes(tag)) onChange([...value, tag])
    setDraft('')
    setActive(0)
  }

  const onKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
    if (showList && (e.key === 'ArrowDown' || e.key === 'ArrowUp')) {
      e.preventDefault()
      setActive((i) => (i + (e.key === 'ArrowDown' ? 1 : matches.length - 1)) % matches.length)
    } else if (e.key === 'Enter' || e.key === ',') {
      e.preventDefault()
      add(showList && e.key === 'Enter' ? matches[active] : draft)
    } else if (e.key === 'Escape' && showList) {
      e.stopPropagation()
      setOpen(false)
    } else if (e.key === 'Backspace' && !draft && value.length > 0) {
      onChange(value.slice(0, -1))
    }
  }

  return (
    <div className="tag-input">
      {value.map((tag) => (
        <span key={tag} className="tag">
          {tag}
          <button type="button" aria-label={`Remove tag ${tag}`} onClick={() => onChange(value.filter((t) => t !== tag))}>
            ×
          </button>
        </span>
      ))}
      <input
        id={id}
        value={draft}
        maxLength={40}
        placeholder={value.length === 0 ? 'e.g. vip, tax' : ''}
        role="combobox"
        aria-expanded={showList}
        aria-controls={`${id}-list`}
        aria-autocomplete="list"
        onChange={(e) => {
          setDraft(e.target.value)
          setActive(0)
          setOpen(true)
        }}
        onKeyDown={onKeyDown}
        onBlur={() => {
          setOpen(false)
          add()
        }}
      />
      {showList && (
        <ul className="tag-suggestions" id={`${id}-list`} role="listbox">
          {matches.map((m, i) => (
            <li key={m} role="option" aria-selected={i === active}>
              {/* onMouseDown so the click lands before the input's blur adds the half-typed text */}
              <button
                type="button"
                tabIndex={-1}
                data-active={i === active}
                onMouseDown={(e) => {
                  e.preventDefault()
                  add(m)
                }}
              >
                {m}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
