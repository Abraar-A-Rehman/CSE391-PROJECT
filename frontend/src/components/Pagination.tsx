import { Icon } from './Icon'

interface Props {
  page: number
  totalPages: number
  onChange: (page: number) => void
}

export function Pagination({ page, totalPages, onChange }: Props) {
  if (totalPages <= 1) return null
  return (
    <nav className="pagination" aria-label="Pagination">
      <button type="button" className="btn btn-small" disabled={page <= 0} onClick={() => onChange(page - 1)}>
        <Icon name="chevronLeft" size={14} /> Previous
      </button>
      <span className="small">
        Page {page + 1} of {totalPages}
      </span>
      <button type="button" className="btn btn-small" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)}>
        Next <Icon name="chevronLeft" size={14} className="flip" />
      </button>
    </nav>
  )
}
