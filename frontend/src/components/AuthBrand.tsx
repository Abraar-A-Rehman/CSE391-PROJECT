import { ThemeToggle } from './ThemeToggle'

/** Logo shown at the top of the sign-in, register and invitation cards, plus the theme switch. */
export function AuthBrand() {
  return (
    <>
      <div className="auth-theme">
        <ThemeToggle />
      </div>
      <div className="brand">
        <span className="brand-logo" aria-hidden="true">
          CM
        </span>
        Client Manager
      </div>
    </>
  )
}
