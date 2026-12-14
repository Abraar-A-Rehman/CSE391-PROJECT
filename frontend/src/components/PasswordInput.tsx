import { useState, type InputHTMLAttributes } from 'react'

/** Password box with a Show / Hide button. */
export function PasswordInput(props: InputHTMLAttributes<HTMLInputElement>) {
  const [visible, setVisible] = useState(false)
  return (
    <div className="password-wrap">
      <input {...props} type={visible ? 'text' : 'password'} />
      <button type="button" className="btn btn-small btn-ghost" aria-label={visible ? 'Hide password' : 'Show password'} onClick={() => setVisible((v) => !v)}>
        {visible ? 'Hide' : 'Show'}
      </button>
    </div>
  )
}

/** Live checklist for the password rule the server enforces (10+ characters, a letter and a number). */
export function PasswordRules({ value }: { value: string }) {
  const rules: [boolean, string][] = [
    [value.length >= 10, '10+ characters'],
    [/[A-Za-z]/.test(value), 'a letter'],
    [/[0-9]/.test(value), 'a number'],
  ]
  return (
    <small className="hint" aria-live="polite" style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
      {rules.map(([ok, label]) => (
        <span key={label} style={{ color: ok ? 'var(--success-text)' : undefined, transition: 'color 0.2s' }}>
          {ok ? '✓' : '○'} {label}
        </span>
      ))}
    </small>
  )
}
