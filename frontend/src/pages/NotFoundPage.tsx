import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <section className="narrow center">
      <h1>Page not found</h1>
      <p>
        <Link to="/clients">Go to clients</Link>
      </p>
    </section>
  )
}
