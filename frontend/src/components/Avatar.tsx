const GRADIENTS = [
  ['#6a4ce2', '#257de0'],
  ['#00b894', '#257de0'],
  ['#f47230', '#ee7fac'],
  ['#257de0', '#00b894'],
  ['#e24d8b', '#6a4ce2'],
  ['#d28e05', '#f47230'],
]

function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '?'
  return ((parts[0][0] ?? '') + (parts.length > 1 ? parts[parts.length - 1][0] : '')).toUpperCase()
}

/** Coloured circle with initials. The colour is stable for a given name. */
export function Avatar({ name, large }: { name: string; large?: boolean }) {
  let hash = 0
  for (const ch of name) hash = (hash * 31 + ch.charCodeAt(0)) | 0
  const [a, b] = GRADIENTS[Math.abs(hash) % GRADIENTS.length]
  return (
    <span className={`avatar${large ? ' avatar-lg' : ''}`} style={{ background: `linear-gradient(135deg, ${a}, ${b})` }} aria-hidden="true">
      {initials(name)}
    </span>
  )
}
